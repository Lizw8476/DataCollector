package com.streamsets.pipeline.stage.origin.bulkapiv2;

import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.offset.OffsetManager;
import com.streamsets.pipeline.lib.salesforce.Bulk2InputConfigBean;
import com.streamsets.pipeline.lib.salesforce.Bulk2RecordCreator;
import com.streamsets.pipeline.lib.salesforce.Bulk2SourceConfigBean;
import com.streamsets.pipeline.lib.salesforce.Bulk2Stage;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceSessionConsumer;
import com.streamsets.pipeline.lib.salesforce.ForceSessionRenewer;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion.SOQLHelper;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2SourceEnvironment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset.Bulk2SourceOffset;
import com.streamsets.pipeline.stage.origin.salesforce.Groups;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jetty.client.HttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soql.SOQLParser;

public class Bulk2Source extends BasePushSource implements Bulk2Stage, ForceSessionConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2Source.class);
   private final Bulk2SourceConfigBean configuration;
   private final Bulk2SourceEnvironment environment;
   private final OffsetManager offsetManager;

   public Bulk2Source(Bulk2SourceConfigBean configuration) {
      this.configuration = configuration;
      this.environment = new Bulk2SourceEnvironment(configuration);
      this.offsetManager = new OffsetManager(Bulk2SourceOffset.class, this.getClass(), new HashMap());
   }

   protected List init() {
      List issues = super.init();
      Optional var10000 = Optional.ofNullable(this.configuration.init(this.getContext(), "conf"));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      if (!this.configuration.disableValidation) {
         try {
            SOQLParser.StatementContext statementContext = ForceUtils.getStatementContext(this.configuration.soqlQuery);
            SOQLParser.ConditionExpressionsContext conditionExpressions = statementContext.conditionExpressions();
            SOQLParser.FieldOrderByListContext fieldOrderByList = statementContext.fieldOrderByList();
            String sobject = statementContext.objectList().getText().toLowerCase();
            if (conditionExpressions == null || !SOQLHelper.checkConditionExpressions(conditionExpressions, sobject, this.configuration.offsetColumn) || fieldOrderByList == null || !SOQLHelper.checkFieldOrderByList(fieldOrderByList, sobject, this.configuration.offsetColumn)) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Bulk2SourceGroups.QUERY.name(), "forceConfig.queryExistingData", Errors.FORCE_07, new Object[]{this.configuration.offsetColumn}));
            }
         } catch (ParseCancellationException var9) {
            LOG.error(Errors.FORCE_27.getMessage(), this.configuration.soqlQuery, var9);
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Bulk2SourceGroups.QUERY.name(), "forceConfig.queryExistingData", Errors.FORCE_27, new Object[]{this.configuration.soqlQuery, var9}));
         }
      }

      if (!this.configuration.disableValidation && StringUtils.isEmpty(this.configuration.initialOffset)) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Bulk2SourceGroups.FORCE.name(), "forceConfig.initialOffset", Errors.FORCE_00, new Object[]{"You must configure an Initial Offset"}));
      }

      if (!this.configuration.disableValidation && StringUtils.isEmpty(this.configuration.offsetColumn)) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Bulk2SourceGroups.FORCE.name(), "forceConfig.queryExistingData", Errors.FORCE_00, new Object[]{"You must configure an Offset Column"}));
      }

      if (!this.configuration.connection.apiVersion.matches("\\d*.0")) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Bulk2SourceGroups.FORCE.name(), "forceConfig.apiVersion", Errors.FORCE_51, new Object[0]));
      }

      if (issues.isEmpty()) {
         try {
            ConnectorConfig partnerConfig = ForceUtils.createPartnerConfig(this.configuration, new ForceSessionRenewer(this));
            this.environment.setPartnerConnection(new PartnerConnection(partnerConfig));
            if (this.configuration.connection.mutualAuth.useMutualAuth) {
               ForceUtils.setupMutualAuth(partnerConfig, this.configuration.connection.mutualAuth);
            }

            LOG.debug("Successfully authenticated as {}", this.configuration.connection.username);
            this.environment.setSobjectType(ForceUtils.getSobjectTypeFromQuery(this.configuration.soqlQuery));
            LOG.debug("Found sobject type {}", this.environment.getSobjectType());
            if (this.environment.getSobjectType() == null) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Bulk2SourceGroups.QUERY.name(), "forceConfig.queryExistingData", Errors.FORCE_00, new Object[]{"Badly formed SOQL Query: " + this.configuration.soqlQuery}));
            }
         } catch (StageException | URISyntaxException | ConnectionException var8) {
            LOG.error("Error connecting to Salesforce", var8);
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Bulk2SourceGroups.FORCE.name(), "forceConfig.authEndpoint", Errors.FORCE_00, new Object[]{ForceUtils.getExceptionCode(var8) + " - " + ForceUtils.getExceptionMessage(var8)}));
         }
      }

      if (issues.isEmpty()) {
         this.environment.setRecordCreator(new Bulk2RecordCreator(this.getContext(), this.configuration, this.environment.getSobjectType()));

         try {
            this.environment.getRecordCreator().init();
         } catch (StageException var7) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(null, null, Errors.FORCE_53, new Object[]{var7}));
         }

         HttpClient httpClient = new HttpClient(ForceUtils.makeSslContextFactory(this.configuration));
         httpClient.setIdleTimeout(7200000L);

         try {
            if (this.configuration.connection.useProxy) {
               ForceUtils.setProxy(httpClient, this.configuration);
            }

            httpClient.start();
         } catch (Exception var6) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "authEndpoint", Errors.FORCE_34, new Object[]{var6}));
         }

         this.environment.setHttpClient(httpClient);
         this.environment.setBulkReader(new Bulk2Reader(this.configuration, this.environment));
      }

      return issues;
   }

   public void produce(Map lastOffsetMap, int maxBatchSize) {
      this.environment.getEventsManager().setStageContext((PushSource.Context)this.getContext());
      int batchSize = Math.min(this.configuration.basicConfig.maxBatchSize, maxBatchSize);
      if (lastOffsetMap != null && !lastOffsetMap.isEmpty()) {
         this.offsetManager.deserialize((String)lastOffsetMap.get("Bulk2LastOffset"));
         if (!this.configuration.incrementalMode && ((Bulk2SourceOffset)this.offsetManager.getCurrentOffsetEntity()).isDone()) {
            this.offsetManager.deserialize(this.configuration.initialOffset);
         }
      } else {
         this.offsetManager.deserialize(this.configuration.initialOffset);
      }

      if (LOG.isDebugEnabled()) {
         LOG.debug(String.format("Input offset (string): %s", this.offsetManager.getCurrentOffsetString()));
         LOG.debug(String.format("Input offset (entity): %s", this.offsetManager.getCurrentOffsetEntity() == null ? "<null>" : ((Bulk2SourceOffset)this.offsetManager.getCurrentOffsetEntity()).toString()));
      }

      Bulk2SourceOffset lastOffset = (Bulk2SourceOffset)this.offsetManager.getCurrentOffsetEntity();
      if (lastOffset.getInitialOffset() == null) {
         lastOffset.setInitialOffset(this.configuration.initialOffset);
      }

      try {
         while(!((PushSource.Context)this.getContext()).isStopped()) {
            long now = System.currentTimeMillis();
            long delay = Math.max(0L, this.environment.getEventsManager().end.get() + TimeUnit.SECONDS.toMillis(this.configuration.queryInterval) - now);
            if (delay > 0L) {
               long sleep = Math.max(delay, 1000L);
               LOG.debug("{} ms remaining until next fetch. Waiting {} milliseconds...", delay, sleep);

               try {
                  Thread.sleep(sleep);
               } catch (InterruptedException var15) {
                  throw new StageException(Errors.FORCE_56, new Object[0]);
               }
            } else {
               Bulk2SourceCollector collector = new Bulk2SourceCollector(this.configuration, (PushSource.Context)this.getContext(), this.environment);
               this.environment.getBulkReader().produce(lastOffset, (PushSource.Context)this.getContext(), collector, batchSize);
               ((Bulk2SourceOffset)this.offsetManager.getCurrentOffsetEntity()).status();
               this.offsetManager.serialize();
            }
         }
      } finally {
         ((Bulk2SourceOffset)this.offsetManager.getCurrentOffsetEntity()).status();
         this.offsetManager.serialize();
         LOG.debug("Output offset (string): {}", this.offsetManager.getCurrentOffsetString());
         LOG.debug("Output offset (entity): {}", this.offsetManager.getCurrentOffsetEntity() == null ? "<null>" : ((Bulk2SourceOffset)this.offsetManager.getCurrentOffsetEntity()).toString());
         ((PushSource.Context)this.getContext()).commitOffset("Bulk2LastOffset", this.offsetManager.getCurrentOffsetString());
      }

   }

   public void destroy() {
      this.environment.getDestroyed().set(true);
      if (this.environment.getBulkReader() != null) {
         this.environment.getBulkReader().destroy();
      }

      if (this.environment.getRecordCreator() != null) {
         this.environment.getRecordCreator().destroy();
      }

      if (this.environment.getHttpClient() != null) {
         try {
            this.environment.getHttpClient().stop();
         } catch (Exception var2) {
         }

         this.environment.getHttpClient().destroy();
      }

      super.destroy();
   }

   public int getNumberOfThreads() {
      return this.configuration.numThreads;
   }

   public Bulk2RecordCreator getRecordCreator() {
      return this.environment.getRecordCreator();
   }

   public PartnerConnection getPartnerConnection() {
      return this.environment.getPartnerConnection();
   }

   public void setPartnerConnection(PartnerConnection partnerConnection) {
      this.environment.setPartnerConnection(partnerConnection);
   }

   public Bulk2InputConfigBean getForceConfig() {
      return this.configuration;
   }
}
