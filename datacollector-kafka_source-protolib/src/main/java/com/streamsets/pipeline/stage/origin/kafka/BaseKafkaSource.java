package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.datacollector.security.kafka.KafkaKerberosUtil;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.kafka.api.ConsumerFactorySettings;
import com.streamsets.pipeline.kafka.api.KafkaOriginGroups;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumer;
import com.streamsets.pipeline.kafka.api.SdcKafkaConsumerFactory;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.KafkaSecurityUtil;
import com.streamsets.pipeline.lib.kafka.MessageKeyUtil;
import com.streamsets.pipeline.lib.kafka.connection.KafkaSecurityOptions;
import com.streamsets.pipeline.lib.kafka.connection.SchemaRegistrySecurityConfig;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseKafkaSource extends BaseSource implements OffsetCommitter {
   private static final Logger LOG = LoggerFactory.getLogger(BaseKafkaSource.class);
   protected final KafkaConfigBean conf;
   protected SdcKafkaConsumer kafkaConsumer;
   private KafkaKerberosUtil kafkaKerberosUtil;
   private String keytabFileName;
   private ErrorRecordHandler errorRecordHandler;
   private DataParserFactory parserFactory;
   private int originParallelism = 0;
   private SdcKafkaValidationUtil kafkaValidationUtil;
   protected static final String ZOOKEEPER_CONNECT = "zookeeperConnect";
   protected static final String CONSUMER_GROUP = "consumerGroup";
   protected static final String TOPIC = "topic";
   protected static final String BROKER_LIST = "metadataBrokerList";
   protected static final String KAFKA_CONFIGS = "kafkaConsumerConfigs";
   private static final String KAFKA_CONFIG_BEAN_SECURITY_PREFIX = "conf.connectionConfig.connection.securityConfig.";

   public BaseKafkaSource(KafkaConfigBean conf) {
      this.conf = conf;
      this.kafkaValidationUtil = SdcKafkaValidationUtilFactory.getInstance().create(conf.overrideConfigurations);
   }

   protected List init() {
      List issues = new ArrayList();
      this.kafkaKerberosUtil = new KafkaKerberosUtil(((Source.Context)this.getContext()).getConfiguration());
      Utils.checkNotNull(this.kafkaKerberosUtil, "kafkaKerberosUtil");
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      if (this.conf.topic == null || this.conf.topic.isEmpty()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.topic", KafkaErrors.KAFKA_05, new Object[0]));
      }

      if (this.conf.maxWaitTime < 1) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.maxWaitTime", KafkaErrors.KAFKA_35, new Object[0]));
      }

      this.conf.init(this.getContext(), issues);
      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.dataFormatConfig.", issues);
      if (this.conf.dataFormat == DataFormat.XML && this.conf.produceSingleRecordPerMessage) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.produceSingleRecordPerMessage", KafkaErrors.KAFKA_40, new Object[0]));
      }

      this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
      this.kafkaValidationUtil.validateKafkaBrokerConnectionString(issues, this.conf.connectionConfig.connection.metadataBrokerList, KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.connectionConfig.connection.metadataBrokerList", this.getContext());
      if (this.conf.connectionConfig.connection.securityConfig.securityOption != null && this.conf.connectionConfig.connection.securityConfig.securityOption.equals(KafkaSecurityOptions.CUSTOM)) {
         KafkaSecurityUtil.validateCustomProperties(this.conf.connectionConfig.connection.securityConfig, KafkaOriginGroups.SECURITY.name(), "conf.connectionConfig.connection.securityConfig.customSecurityProperties", issues, this.getContext());
      }

      KafkaSecurityUtil.validateAdditionalProperties(this.conf.connectionConfig.connection.securityConfig, this.conf.kafkaConsumerConfigs, this.conf.overrideConfigurations, KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaConsumerConfigs", issues, this.getContext());
      KafkaSecurityUtil.addSecurityConfigs(this.conf.connectionConfig.connection.securityConfig, this.conf.kafkaConsumerConfigs, this.conf.overrideConfigurations);
      if (this.conf.connectionConfig.connection.securityConfig.provideKeytab && this.kafkaValidationUtil.isProvideKeytabAllowed(issues, this.getContext())) {
         this.keytabFileName = this.kafkaKerberosUtil.saveUserKeytab(this.conf.connectionConfig.connection.securityConfig.userKeytab.get(), this.conf.connectionConfig.connection.securityConfig.userPrincipal, this.conf.kafkaConsumerConfigs, issues, this.getContext());
      }

      try {
         int partitionCount = this.kafkaValidationUtil.getPartitionCount(this.conf.connectionConfig.connection.metadataBrokerList, this.conf.topic, new HashMap(this.conf.kafkaConsumerConfigs), 3, 1000L);
         if (partitionCount < 1) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.topic", KafkaErrors.KAFKA_42, new Object[]{this.conf.topic}));
         } else {
            this.originParallelism = partitionCount;
         }
      } catch (StageException var6) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.topic", KafkaErrors.KAFKA_41, new Object[]{this.conf.topic, var6.toString(), var6}));
      }

      this.kafkaValidationUtil.validateZkConnectionString(issues, this.conf.zookeeperConnect, KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.zookeeperConnect", this.getContext());
      if (this.conf.consumerGroup == null || this.conf.consumerGroup.isEmpty()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.consumerGroup", KafkaErrors.KAFKA_33, new Object[0]));
      }

      if (!this.conf.overrideConfigurations) {
         this.validateAdditionalProperties(this.conf.kafkaConsumerConfigs, issues);
      }

      if (issues.isEmpty()) {
         Map kafkaConsumerConfigs = new HashMap();
         kafkaConsumerConfigs.put("key.deserializer", this.conf.keyDeserializer.getKeyClass());
         kafkaConsumerConfigs.put("value.deserializer", this.conf.valueDeserializer.getValueClass());
         kafkaConsumerConfigs.put("schema.registry.url", this.conf.dataFormatConfig.schemaRegistryUrls);
         if (this.conf.dataFormatConfig.schemaRegistrySecurityConfig != null) {
            SchemaRegistrySecurityConfig var10000 = this.conf.dataFormatConfig.schemaRegistrySecurityConfig;
            Objects.requireNonNull(kafkaConsumerConfigs);
            var10000.putInto(kafkaConsumerConfigs::put);
         }

         String userInfo = this.conf.dataFormatConfig.basicAuth.get();
         if (!userInfo.isEmpty()) {
            kafkaConsumerConfigs.put("basic.auth.credentials.source", "USER_INFO");
            kafkaConsumerConfigs.put("basic.auth.user.info", userInfo);
         }

         kafkaConsumerConfigs.putAll(this.conf.kafkaConsumerConfigs);
         ConsumerFactorySettings settings = new ConsumerFactorySettings(this.conf.zookeeperConnect, this.conf.connectionConfig.connection.metadataBrokerList, this.conf.topic, this.conf.maxWaitTime, (Source.Context)this.getContext(), kafkaConsumerConfigs, this.conf.consumerGroup, this.conf.maxBatchSize, this.conf.timestampsEnabled, this.conf.kafkaAutoOffsetReset.name(), this.conf.timestampToSearchOffsets, this.conf.overrideConfigurations);
         this.kafkaConsumer = SdcKafkaConsumerFactory.create(settings).create();
         this.kafkaConsumer.validate(issues, this.getContext());
      }

      return issues;
   }

   public int getParallelism() throws StageException {
      if (this.originParallelism == 0) {
         this.originParallelism = this.kafkaValidationUtil.getPartitionCount(this.conf.connectionConfig.connection.metadataBrokerList, this.conf.topic, new HashMap(this.conf.kafkaConsumerConfigs), 3, 1000L);
         if (this.originParallelism < 1) {
            throw new StageException(KafkaErrors.KAFKA_42, new Object[]{this.conf.topic});
         }
      }

      return this.originParallelism;
   }

   protected List processKafkaMessageDefault(Object messageKey, String partition, long offset, String messageId, byte[] payload) throws StageException {
      return this.processKafkaMessageDefault(messageKey, partition, offset, messageId, payload, 0L, "");
   }

   protected List processKafkaMessageDefault(Object messageKey, String partition, long offset, String messageId, byte[] payload, long timestamp, String timestampType) throws StageException {
      List records = new ArrayList();
      if (payload == null) {
         Record record = ((Source.Context)this.getContext()).createRecord(messageId);
         record.set(Field.create(messageKey.toString()));
         this.errorRecordHandler.onError(new OnRecordErrorException(record, KafkaErrors.KAFKA_74, new Object[]{messageId}));
      } else {
         Record record;
         try {
            DataParser parser = ((DataParserFactory)Utils.checkNotNull(this.parserFactory, "Initialization failed")).getParser(messageId, payload);

            try {
               record = null;

               boolean recoverableExceptionHit;
               do {
                  try {
                     recoverableExceptionHit = false;
                     record = parser.parse();
                  } catch (RecoverableDataParserException var17) {
                     recoverableExceptionHit = true;
                     handleException(this.getContext(), (ToErrorContext)this.getContext(), messageId, var17, var17.getUnparsedRecord());
                     continue;
                  }

                  if (record != null) {
                     if (timestamp != 0L) {
                        record.getHeader().setAttribute("timestamp", String.valueOf(timestamp));
                        record.getHeader().setAttribute("timestampType", timestampType);
                     }

                     record.getHeader().setAttribute("topic", this.conf.topic);
                     record.getHeader().setAttribute("partition", partition);
                     record.getHeader().setAttribute("offset", String.valueOf(offset));

                     try {
                        MessageKeyUtil.handleMessageKey(messageKey, this.conf.keyCaptureMode, record, this.conf.keyCaptureField, this.conf.keyCaptureAttribute);
                     } catch (Exception var16) {
                        throw new OnRecordErrorException(record, KafkaErrors.KAFKA_201, new Object[]{partition, offset, var16.getMessage(), var16});
                     }

                     records.add(record);
                  }
               } while(record != null || recoverableExceptionHit);
            } catch (Throwable var18) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var15) {
                     var18.addSuppressed(var15);
                  }
               }

               throw var18;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (DataParserException | IOException var19) {
            record = ((Source.Context)this.getContext()).createRecord(messageId);
            record.set(Field.create(payload));
            String exMessage = var19.toString();
            if (var19.getClass().toString().equals("class com.fasterxml.jackson.core.JsonParseException")) {
               exMessage = "Cannot parse JSON from record";
            }

            this.errorRecordHandler.onError(new OnRecordErrorException(record, KafkaErrors.KAFKA_37, new Object[]{messageId, exMessage, var19}));
         }

         if (this.conf.produceSingleRecordPerMessage) {
            List list = new ArrayList();
            records.forEach((recordx) -> {
               list.add(recordx.get());
            });
            if (!list.isEmpty()) {
               record = (Record)records.get(0);
               record.set(Field.create(Type.LIST, list));
               records.clear();
               records.add(record);
            }
         }
      }

      return records;
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      this.kafkaKerberosUtil.deleteUserKeytabIfExists(this.keytabFileName, this.getContext());
   }

   private static void handleException(Stage.Context stageContext, ToErrorContext errorContext, String messageId, Exception ex, Record record) throws StageException {
      switch (stageContext.getOnErrorRecord()) {
         case TO_ERROR:
            errorContext.toError(record, KafkaErrors.KAFKA_37, new Object[]{messageId, ex.toString(), ex});
         case DISCARD:
            return;
         case STOP_PIPELINE:
            if (ex instanceof StageException) {
               throw (StageException)ex;
            }

            throw new StageException(KafkaErrors.KAFKA_37, new Object[]{messageId, ex.toString(), ex});
         default:
            throw new IllegalStateException(Utils.format("Unknown on error value '{}'", new Object[]{stageContext, ex}));
      }
   }

   protected void validateAdditionalProperties(Map additionalProperties, List issues) {
      Set forbiddenProperties = new HashSet(Arrays.asList("key.deserializer", "value.deserializer", "schema.registry.url"));
      if (!this.conf.dataFormatConfig.basicAuth.get().isEmpty()) {
         forbiddenProperties.addAll(Arrays.asList("basic.auth.credentials.source", "basic.auth.user.info"));
      }

      forbiddenProperties.retainAll(additionalProperties.keySet());
      if (!forbiddenProperties.isEmpty()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(KafkaOriginGroups.KAFKA.name(), "kafkaConfigBean.kafkaConsumerConfigs", KafkaErrors.KAFKA_14, new Object[]{String.join(", ", forbiddenProperties)}));
      }

   }
}
