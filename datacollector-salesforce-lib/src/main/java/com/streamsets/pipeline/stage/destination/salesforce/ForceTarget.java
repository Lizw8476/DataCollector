package com.streamsets.pipeline.stage.destination.salesforce;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.Multimap;
import com.sforce.async.AsyncApiException;
import com.sforce.async.BulkConnection;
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
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceFieldMapping;
import com.streamsets.pipeline.lib.salesforce.ForceSessionConsumer;
import com.streamsets.pipeline.lib.salesforce.ForceSessionRenewer;
import com.streamsets.pipeline.lib.salesforce.ForceTargetConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.net.URISyntaxException;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceTarget extends BaseTarget implements ForceSessionConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(ForceTarget.class);
   private static final String SOBJECT_NAME = "sObjectNameTemplate";
   private static final String EXTERNAL_ID_NAME = "externalIdField";
   private static final String CONF_PREFIX = "conf";
   private ErrorRecordHandler errorRecordHandler;
   public final ForceTargetConfigBean conf;
   public ELVars externalIdFieldVars;
   public ELEval externalIdFieldEval;
   private final boolean useCompression;
   private final boolean showTrace;
   private SortedMap customMappings;
   private PartnerConnection partnerConnection;
   private BulkConnection bulkConnection;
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

   public ForceTarget(ForceTargetConfigBean conf, boolean useCompression, boolean showTrace) {
      this.conf = conf;
      this.useCompression = useCompression;
      this.showTrace = showTrace;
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
      ELUtils.validateExpression(this.conf.sObjectNameTemplate, context, Groups.FORCE.getLabel(), "sObjectNameTemplate", Errors.FORCE_12, issues);
      this.externalIdFieldVars = ((Target.Context)this.getContext()).createELVars();
      this.externalIdFieldEval = context.createELEval("externalIdField");
      ELUtils.validateExpression(this.conf.externalIdField, context, Groups.FORCE.getLabel(), "externalIdField", Errors.FORCE_24, issues);
      String var8 = this.conf.connection.apiVersion;
      Objects.requireNonNull(this.conf.connection);
      if (!var8.matches("\\d+\\.?\\d+\\.?\\d+")) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.apiVersion", Errors.FORCE_51, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.customMappings = new TreeMap();
         Iterator var3 = this.conf.fieldMapping.iterator();

         while(var3.hasNext()) {
            ForceFieldMapping mapping = (ForceFieldMapping)var3.next();
            String salesforceField = this.conf.useBulkAPI && BULK_LOADER_FIELD_PATTERN.matcher(mapping.salesforceField).matches() ? mapping.salesforceField.replace(':', '.') : mapping.salesforceField;
            this.customMappings.put(salesforceField, mapping.sdcField);
         }

         try {
            ConnectorConfig partnerConfig = ForceUtils.createPartnerConfig(this.conf, new ForceSessionRenewer(this));
            this.partnerConnection = Connector.newConnection(partnerConfig);
            if (this.conf.connection.mutualAuth.useMutualAuth) {
               ForceUtils.setupMutualAuth(partnerConfig, this.conf.connection.mutualAuth);
            }

            this.bulkConnection = ForceUtils.getBulkConnection(partnerConfig, this.conf);
            LOG.info("Successfully authenticated as {}", this.conf.connection.username);
         } catch (AsyncApiException | StageException | URISyntaxException | ConnectionException var6) {
            LOG.error("Can't connect to SalesForce", var6);
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "connectorConfig", Errors.FORCE_00, new Object[]{ForceUtils.getExceptionCode(var6) + ", " + ForceUtils.getExceptionMessage(var6)}));
         }
      }

      return issues;
   }

   public void destroy() {
      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      }

      Multimap partitions = ELUtils.partitionBatchByExpression(this.sObjectNameEval, this.sObjectNameVars, this.conf.sObjectNameTemplate, batch);
      Set sObjectNames = partitions.keySet();
      Iterator var4 = sObjectNames.iterator();

      while(var4.hasNext()) {
         String sObjectName = (String)var4.next();
         ForceWriter writer = (ForceWriter)this.forceWriters.getUnchecked(new ApiAndSObject(this.conf.useBulkAPI, sObjectName));
         List errors = writer.writeBatch(sObjectName, partitions.get(sObjectName), this);
         Iterator var8 = errors.iterator();

         while(var8.hasNext()) {
            OnRecordErrorException error = (OnRecordErrorException)var8.next();
            this.errorRecordHandler.onError(error);
         }
      }

   }

   private class ForceWriterLoader extends CacheLoader<ApiAndSObject, ForceWriter> {
      private ForceWriterLoader() {
      }

      public ForceWriter load(ApiAndSObject key) throws ConnectionException {
         return (ForceWriter)(key.bulkApi ? new ForceBulkWriter(ForceTarget.this.partnerConnection, key.sObject, ForceTarget.this.customMappings, ForceTarget.this.bulkConnection, (Target.Context)ForceTarget.this.getContext()) : new ForceSoapWriter(ForceTarget.this.partnerConnection, key.sObject, ForceTarget.this.customMappings));
      }

      // $FF: synthetic method
      ForceWriterLoader(Object x1) {
         this();
      }
   }

   private class ApiAndSObject {
      public boolean bulkApi;
      public String sObject;

      public ApiAndSObject(boolean bulkApi, String sObject) {
         this.bulkApi = bulkApi;
         this.sObject = sObject;
      }
   }
}
