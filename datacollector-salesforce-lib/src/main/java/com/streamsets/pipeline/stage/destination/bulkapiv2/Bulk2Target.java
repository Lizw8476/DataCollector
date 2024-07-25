package com.streamsets.pipeline.stage.destination.bulkapiv2;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.Multimap;
import com.sforce.soap.partner.Connector;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.salesforce.Bulk2TargetConfigBean;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceFieldMapping;
import com.streamsets.pipeline.lib.salesforce.ForceSessionConsumer;
import com.streamsets.pipeline.lib.salesforce.ForceSessionRenewer;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.eclipse.jetty.client.HttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2Target extends BaseTarget implements ForceSessionConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2Target.class);
   private static final String SOBJECT_NAME = "sObjectNameTemplate";
   private static final String EXTERNAL_ID_NAME = "externalIdField";
   private static final String CONF_PREFIX = "conf";
   private ErrorRecordHandler errorRecordHandler;
   public final Bulk2TargetConfigBean conf;
   public ELVars externalIdFieldVars;
   public ELEval externalIdFieldEval;
   private SortedMap customMappings;
   private PartnerConnection partnerConnection;
   private HttpClient httpClient;
   private ELVars sObjectNameVars;
   private ELEval sObjectNameEval;
   private static final String BULK_LOADER_FIELD_SYNTAX = "^[a-zA-Z_]\\w*:[a-zA-Z_]\\w*$";
   private static final Pattern BULK_LOADER_FIELD_PATTERN = Pattern.compile("^[a-zA-Z_]\\w*:[a-zA-Z_]\\w*$");
   protected LoadingCache forceWriters;
   protected final CacheCleaner cacheCleaner;

   public void setPartnerConnection(PartnerConnection partnerConnection) {
      this.partnerConnection = partnerConnection;
   }

   public ForceConfigBean getForceConfig() {
      return this.conf;
   }

   public Bulk2Target(Bulk2TargetConfigBean conf) {
      this.conf = conf;
      CacheBuilder cacheBuilder = CacheBuilder.newBuilder().maximumSize(500L).expireAfterAccess(1L, TimeUnit.HOURS);
      if (LOG.isDebugEnabled()) {
         cacheBuilder.recordStats();
      }

      this.forceWriters = cacheBuilder.build(new ForceWriterLoader());
      this.cacheCleaner = new CacheCleaner(this.forceWriters, "ForceTarget", 600000L);
   }

   protected List init() {
      List issues = super.init();
      Target.Context context = (Target.Context)this.getContext();
      Optional var10000 = Optional.ofNullable(this.conf.init(context, "conf"));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      this.errorRecordHandler = new DefaultErrorRecordHandler(context);
      this.sObjectNameVars = ((Target.Context)this.getContext()).createELVars();
      this.sObjectNameEval = context.createELEval("sObjectNameTemplate");
      ELUtils.validateExpression(this.conf.sObjectNameTemplate, context, Bulk2TargetGroups.FORCE.getLabel(), "sObjectNameTemplate", Errors.FORCE_12, issues);
      this.externalIdFieldVars = ((Target.Context)this.getContext()).createELVars();
      this.externalIdFieldEval = context.createELEval("externalIdField");
      ELUtils.validateExpression(this.conf.externalIdField, context, Bulk2TargetGroups.FORCE.getLabel(), "externalIdField", Errors.FORCE_24, issues);
      if (!this.conf.connection.apiVersion.matches("\\d*.0")) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Bulk2TargetGroups.FORCE.name(), "forceConfig.apiVersion", Errors.FORCE_51, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.customMappings = new TreeMap();
         Iterator var3 = this.conf.fieldMapping.iterator();

         while(var3.hasNext()) {
            ForceFieldMapping mapping = (ForceFieldMapping)var3.next();
            String salesforceField = BULK_LOADER_FIELD_PATTERN.matcher(mapping.salesforceField).matches() ? mapping.salesforceField.replace(':', '.') : mapping.salesforceField;
            this.customMappings.put(salesforceField, mapping.sdcField);
         }

         try {
            ConnectorConfig partnerConfig = ForceUtils.createPartnerConfig(this.conf, new ForceSessionRenewer(this));
            this.partnerConnection = Connector.newConnection(partnerConfig);
            if (this.conf.connection.mutualAuth.useMutualAuth) {
               ForceUtils.setupMutualAuth(partnerConfig, this.conf.connection.mutualAuth);
            }

            LOG.info("Successfully authenticated as {}", this.conf.connection.username);
            this.httpClient = new HttpClient(ForceUtils.makeSslContextFactory(this.conf));
            this.httpClient.setIdleTimeout(7200000L);
            if (this.conf.connection.useProxy) {
               ForceUtils.setProxy(this.httpClient, this.conf);
            }

            this.httpClient.start();
         } catch (Exception var6) {
            LOG.error("Can't connect to SalesForce", var6);
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Bulk2TargetGroups.FORCE.name(), "connectorConfig", Errors.FORCE_00, new Object[]{ForceUtils.getExceptionCode(var6) + ", " + ForceUtils.getExceptionMessage(var6)}));
         }
      }

      return issues;
   }

   public void destroy() {
      if (this.httpClient != null) {
         try {
            this.httpClient.stop();
         } catch (Exception var2) {
         }

         this.httpClient.destroy();
      }

      super.destroy();
   }

   public void write(Batch batch) {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      }

      Multimap partitions = ELUtils.partitionBatchByExpression(this.sObjectNameEval, this.sObjectNameVars, this.conf.sObjectNameTemplate, batch);
      Set sObjectNames = partitions.keySet();
      Iterator var4 = sObjectNames.iterator();

      while(var4.hasNext()) {
         String sObjectName = (String)var4.next();
         Bulk2Writer writer = (Bulk2Writer)this.forceWriters.getUnchecked(sObjectName);
         List errors = null;

         try {
            errors = writer.writeBatch(sObjectName, partitions.get(sObjectName), this);
         } catch (InterruptedException var10) {
            Thread.currentThread().interrupt();
            throw new StageException(Errors.FORCE_57, new Object[]{var10});
         }

         Iterator var8 = errors.iterator();

         while(var8.hasNext()) {
            OnRecordErrorException error = (OnRecordErrorException)var8.next();
            this.errorRecordHandler.onError(error);
         }
      }

   }

   private class ForceWriterLoader extends CacheLoader<String, Bulk2Writer> {
      private ForceWriterLoader() {
      }

      public Bulk2Writer load(String key) throws ConnectionException {
         return new Bulk2Writer(Bulk2Target.this.partnerConnection, key, Bulk2Target.this.customMappings, Bulk2Target.this.httpClient, Bulk2Target.this.conf.connection.apiVersion, Bulk2Target.this.conf.queryTimeout, (Target.Context)Bulk2Target.this.getContext());
      }

      // $FF: synthetic method
      ForceWriterLoader(Object x1) {
         this();
      }
   }
}
