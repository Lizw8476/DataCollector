package com.streamsets.pipeline.stage.processor.bulk2lookup;

import com.google.common.cache.CacheBuilder;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.salesforce.Bulk2InputConfigBean;
import com.streamsets.pipeline.lib.salesforce.Bulk2LookupConfigBean;
import com.streamsets.pipeline.lib.salesforce.Bulk2RecordCreator;
import com.streamsets.pipeline.lib.salesforce.Bulk2Stage;
import com.streamsets.pipeline.lib.salesforce.DataType;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceSDCFieldMapping;
import com.streamsets.pipeline.lib.salesforce.ForceSessionConsumer;
import com.streamsets.pipeline.lib.salesforce.ForceSessionRenewer;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2LookupProcessorEnvironment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.SalesforceFieldDescriptor;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.origin.salesforce.Groups;
import com.streamsets.pipeline.stage.processor.kv.EvictionPolicyType;
import java.net.URISyntaxException;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jetty.client.HttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2LookupProcessor extends SingleLaneRecordProcessor implements Bulk2Stage, ForceSessionConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2LookupProcessor.class);
   private final Bulk2LookupConfigBean configuration;
   private final Bulk2LookupProcessorEnvironment environment;

   public Bulk2LookupProcessor(Bulk2LookupConfigBean configuration) {
      this.configuration = configuration;
      this.environment = new Bulk2LookupProcessorEnvironment(configuration);
   }

   protected List init() {
      List issues = super.init();
      Optional var10000 = Optional.ofNullable(this.configuration.init(this.getContext(), "conf"));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      this.environment.setErrorRecordHandler(new DefaultErrorRecordHandler((Processor.Context)this.getContext()));
      this.environment.setQueryEval(((Processor.Context)this.getContext()).createELEval("soqlQuery"));
      if (!this.configuration.connection.apiVersion.matches("\\d*.0")) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.apiVersion", Errors.FORCE_51, new Object[0]));
      }

      if (issues.isEmpty()) {
         try {
            ConnectorConfig partnerConfig = ForceUtils.createPartnerConfig(this.configuration, new ForceSessionRenewer(this));
            this.environment.setPartnerConnection(new PartnerConnection(partnerConfig));
            if (this.configuration.connection.mutualAuth.useMutualAuth) {
               ForceUtils.setupMutualAuth(partnerConfig, this.configuration.connection.mutualAuth);
            }

            LOG.info("Successfully authenticated as {}", this.configuration.connection.username);
         } catch (StageException | URISyntaxException | ConnectionException var6) {
            LOG.error("Error connecting to Salesforce", var6);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.authEndpoint", Errors.FORCE_00, new Object[]{ForceUtils.getExceptionCode(var6) + " - " + ForceUtils.getExceptionMessage(var6)}));
         }
      }

      ForceSDCFieldMapping mapping;
      for(Iterator var7 = this.configuration.fieldMappings.iterator(); var7.hasNext(); this.environment.getFieldsDescriptors().put(mapping.salesforceField.toLowerCase(), new SalesforceFieldDescriptor(mapping.salesforceField, mapping.sdcField, mapping.defaultValue, mapping.dataType))) {
         mapping = (ForceSDCFieldMapping)var7.next();
         LOG.debug("Mapping Salesforce field {} to SDC field {}", mapping.salesforceField, mapping.sdcField);
         if (!StringUtils.isEmpty(mapping.defaultValue) && mapping.dataType == DataType.USE_SALESFORCE_TYPE) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.fieldMappings", Errors.FORCE_18, new Object[]{mapping.salesforceField}));
         }
      }

      if (issues.isEmpty()) {
         HttpClient httpClient = new HttpClient(ForceUtils.makeSslContextFactory(this.configuration));
         httpClient.setIdleTimeout(7200000L);

         try {
            if (this.configuration.connection.useProxy) {
               ForceUtils.setProxy(httpClient, this.configuration);
            }

            httpClient.start();
         } catch (Exception var5) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.authEndpoint", Errors.FORCE_62, new Object[]{var5.getMessage()}));
         }

         this.environment.setHttpClient(httpClient);
      }

      if (issues.isEmpty() && this.configuration.cacheConfig.enabled) {
         CacheBuilder cacheBuilder = CacheBuilder.newBuilder();
         if (LOG.isDebugEnabled()) {
            cacheBuilder.recordStats();
         }

         long cacheMaxSize = this.configuration.cacheConfig.maxSize == -1L ? Long.MAX_VALUE : this.configuration.cacheConfig.maxSize;
         if (this.configuration.cacheConfig.evictionPolicyType == EvictionPolicyType.EXPIRE_AFTER_ACCESS) {
            cacheBuilder.maximumSize(cacheMaxSize).expireAfterAccess(this.configuration.cacheConfig.expirationTime, this.configuration.cacheConfig.timeUnit);
         } else {
            if (this.configuration.cacheConfig.evictionPolicyType != EvictionPolicyType.EXPIRE_AFTER_WRITE) {
               throw new IllegalArgumentException(Utils.format("Unrecognized EvictionPolicyType: '{}'", new Object[]{this.configuration.cacheConfig.evictionPolicyType}));
            }

            cacheBuilder.maximumSize(cacheMaxSize).expireAfterWrite(this.configuration.cacheConfig.expirationTime, this.configuration.cacheConfig.timeUnit);
         }

         this.environment.setCache(cacheBuilder.build());
         this.environment.setCacheCleaner(new CacheCleaner(this.environment.getCache(), "Bulk2LookupProcessor", 600000L));
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      String token = UUID.randomUUID().toString();
      LOG.debug("Starting Salesforce Bulk API 2 Lookup batch {} processing...", token);
      long start = System.currentTimeMillis();
      this.openBatch(batch, batchMaker);
      super.process(batch, batchMaker);
      this.closeBatch(batch, batchMaker);
      long end = System.currentTimeMillis();
      LOG.debug("Finished Salesforce Bulk 2 API Lookup batch {} processing. Time spent: {} milliseconds", token, end - start);
   }

   private void openBatch(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      if (batch.getRecords().hasNext()) {
         if (this.environment.getRecordCreator() != null) {
            this.environment.getRecordCreator().clearMetadataCache();
         }
      } else if (this.configuration.cacheConfig.enabled) {
         this.environment.getCacheCleaner().periodicCleanUp();
      }

      this.environment.setBulkSeeker(new Bulk2Seeker(this.configuration, this.environment));
      this.environment.getBulkSeeker().openBatch(batch, batchMaker, (Processor.Context)this.getContext());
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      int batchSize = 20000;
      Bulk2LookupProcessorCollector collector = new Bulk2LookupProcessorCollector(this.configuration, (Processor.Context)this.getContext(), this.environment);
      this.environment.getBulkSeeker().produce(collector, batchSize, record);
   }

   private void closeBatch(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      this.environment.getBulkSeeker().closeBatch(batch, batchMaker, (Processor.Context)this.getContext());
   }

   public void destroy() {
      this.environment.getDestroyed().set(true);
      if (this.environment.getBulkSeeker() != null) {
         this.environment.getBulkSeeker().destroy();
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

   public PartnerConnection getPartnerConnection() {
      return this.environment.getPartnerConnection();
   }

   public void setPartnerConnection(PartnerConnection partnerConnection) {
      this.environment.setPartnerConnection(partnerConnection);
   }

   public Bulk2RecordCreator getRecordCreator() {
      return this.environment.getRecordCreator();
   }

   public Bulk2InputConfigBean getForceConfig() {
      return this.configuration;
   }
}
