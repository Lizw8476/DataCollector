package com.streamsets.pipeline.stage.destination.kinesis;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.kinesis.producer.Attempt;
import com.amazonaws.services.kinesis.producer.KinesisProducer;
import com.amazonaws.services.kinesis.producer.KinesisProducerConfiguration;
import com.amazonaws.services.kinesis.producer.UserRecordResult;
import com.google.common.util.concurrent.ListenableFuture;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.lib.ResponseType;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import com.streamsets.pipeline.stage.lib.kinesis.ExpressionPartitioner;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisUtil;
import com.streamsets.pipeline.stage.lib.kinesis.Partitioner;
import com.streamsets.pipeline.stage.lib.kinesis.RandomPartitioner;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KinesisTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(KinesisTarget.class);
   private final KinesisProducerConfigBean conf;
   private final ToOriginResponseConfig responseConf;
   private final Properties additionalConfigs = new Properties();
   private ErrorRecordHandler errorRecordHandler;
   private DataGeneratorFactory generatorFactory;
   private KinesisProducer kinesisProducer;
   private Partitioner partitioner;
   private ELEval partitionEval;
   private ELVars partitionVars;

   public KinesisTarget(KinesisProducerConfigBean conf, ToOriginResponseConfig responseConf) {
      this.conf = conf;
      this.responseConf = responseConf;
      this.additionalConfigs.putAll(conf.producerConfigs);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.createPartitioner(issues);
      this.partitionEval = ((Target.Context)this.getContext()).createELEval("partitionExpression");
      this.partitionVars = ((Target.Context)this.getContext()).createELVars();
      if (this.conf.partitionStrategy == PartitionStrategy.EXPRESSION) {
         ELUtils.validateExpression(this.conf.partitionExpression, this.getContext(), Groups.KINESIS.name(), "kinesisConfig.partitionExpression", Errors.KINESIS_05, issues);
      }

      if (this.conf.connection.region == AwsRegion.OTHER && (this.conf.connection.endpoint == null || this.conf.connection.endpoint.isEmpty())) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.endpoint", Errors.KINESIS_09, new Object[0]));
         return issues;
      } else {
         KinesisUtil.checkStreamExists(new ClientConfiguration(), this.conf.connection, this.conf.streamName, issues, this.getContext());
         if (issues.isEmpty()) {
            this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.KINESIS.name(), "kinesisConfig.dataGeneratorFormatConfig", issues);
            this.generatorFactory = this.conf.dataFormatConfig.getDataGeneratorFactory();

            try {
               KinesisProducerConfiguration producerConfig = KinesisProducerConfiguration.fromProperties(this.additionalConfigs);
               if (!this.conf.preserveOrdering) {
                  producerConfig.setAggregationEnabled(this.conf.enableAggregation);
               }

               Regions region = AWSUtil.getRegion(this.conf.connection.region, this.conf.connection.endpoint);
               if (region == null) {
                  issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.endpoint", Errors.KINESIS_19, new Object[0]));
               } else {
                  producerConfig.setRegion(region.getName());
                  producerConfig.setRegion(region.getName().toLowerCase()).setCredentialsProvider(AWSKinesisUtil.getCredentialsProvider(this.conf.connection.awsConfig, this.getContext(), region, this.conf.connection.endpoint));
                  if (this.kinesisProducer == null) {
                     this.kinesisProducer = new KinesisProducer(producerConfig);
                  }
               }
            } catch (StageException var4) {
               LOG.error(Utils.format(Errors.KINESIS_12.getMessage(), new Object[]{var4.toString()}), var4);
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.awsConfig.awsAccessKeyId", Errors.KINESIS_12, new Object[]{var4.toString()}));
            }

            KinesisUtil.publishLineageEvent(this.getContext(), this.conf, LineageEventType.ENTITY_WRITTEN);
         }

         return issues;
      }
   }

   private void createPartitioner(List issues) {
      switch (this.conf.partitionStrategy) {
         case RANDOM:
            this.partitioner = new RandomPartitioner();
            break;
         case EXPRESSION:
            this.partitioner = new ExpressionPartitioner();
            break;
         default:
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.partitionStrategy", Errors.KINESIS_02, new Object[]{this.conf.partitionStrategy}));
      }

   }

   public void destroy() {
      if (this.kinesisProducer != null) {
         this.kinesisProducer.flushSync();
         this.kinesisProducer.destroy();
         this.kinesisProducer = null;
      }

      super.destroy();
   }

   public void write(Batch batch) {
      Iterator batchIterator = batch.getRecords();
      List putFutures = new LinkedList();

      while(batchIterator.hasNext()) {
         Record record = (Record)batchIterator.next();
         ByteArrayOutputStream bytes = new ByteArrayOutputStream(1048576);

         try {
            DataGenerator generator = this.generatorFactory.getGenerator(bytes);
            generator.write(record);
            generator.close();
            if (bytes.size() > 1048576) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KINESIS_08, new Object[]{bytes.size()}));
            } else {
               ByteBuffer data = ByteBuffer.wrap(bytes.toByteArray());
               String partitionerKey = null;
               if (this.conf.partitionStrategy == PartitionStrategy.EXPRESSION) {
                  RecordEL.setRecordInContext(this.partitionVars, record);

                  try {
                     partitionerKey = (String)this.partitionEval.eval(this.partitionVars, this.conf.partitionExpression, String.class);
                  } catch (ELEvalException var11) {
                     LOG.error(Errors.KINESIS_06.getMessage(), new Object[]{this.conf.partitionExpression, record.getHeader().getSourceId(), var11});
                     throw new StageException(Errors.KINESIS_06, new Object[]{this.conf.partitionExpression, record.getHeader().getSourceId(), var11.toString()});
                  }
               }

               String partitionKey = this.partitioner.partition(partitionerKey);
               if (this.conf.preserveOrdering) {
                  Future resultFuture = this.kinesisProducer.addUserRecord(this.conf.streamName, partitionKey, data);
                  this.getAndCheck(resultFuture);
                  this.kinesisProducer.flushSync();
               } else {
                  putFutures.add(this.kinesisProducer.addUserRecord(this.conf.streamName, partitionKey, data));
               }

               if (this.responseConf.sendResponseToOrigin && this.responseConf.responseType.equals(ResponseType.SUCCESS_RECORDS)) {
                  ((Target.Context)this.getContext()).toSourceResponse(record);
               }
            }
         } catch (IOException var12) {
            LOG.error(Errors.KINESIS_05.getMessage(), new Object[]{record, var12.toString(), var12});
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KINESIS_05, new Object[]{record, var12.toString(), var12}));
         }
      }

      Iterator var13 = putFutures.iterator();

      while(var13.hasNext()) {
         ListenableFuture future = (ListenableFuture)var13.next();
         this.getAndCheck(future);
      }

      this.kinesisProducer.flushSync();
   }

   private void getAndCheck(Future future) {
      try {
         UserRecordResult result = (UserRecordResult)future.get();
         if (!result.isSuccessful()) {
            Iterator var3 = result.getAttempts().iterator();

            while(var3.hasNext()) {
               Attempt attempt = (Attempt)var3.next();
               LOG.error("Failed to put record: {}", attempt.getErrorMessage());
            }

            throw new StageException(Errors.KINESIS_00, new Object[]{((Attempt)result.getAttempts().get(0)).getErrorMessage()});
         }

         if (this.responseConf.sendResponseToOrigin && this.responseConf.responseType.equals(ResponseType.DESTINATION_RESPONSE)) {
            ((Target.Context)this.getContext()).toSourceResponse(this.generateDestResponseRecord(result));
         }
      } catch (ExecutionException | InterruptedException var5) {
         LOG.error("Pipeline is shutting down.", var5);
         this.kinesisProducer.flushSync();
      }

   }

   private Record generateDestResponseRecord(UserRecordResult result) {
      Record record = ((Target.Context)this.getContext()).createRecord("responseRecord");
      List attemptsVal = new ArrayList();
      Iterator var4 = result.getAttempts().iterator();

      while(var4.hasNext()) {
         Attempt attempt = (Attempt)var4.next();
         LinkedHashMap attemptVal = new LinkedHashMap();
         attemptVal.put("delay", Field.create(attempt.getDelay()));
         attemptVal.put("duration", Field.create(attempt.getDuration()));
         attemptVal.put("errorMessage", Field.create(attempt.getErrorMessage()));
         attemptVal.put("errorCode", Field.create(attempt.getErrorCode()));
         attemptVal.put("success", Field.create(attempt.isSuccessful()));
         attemptsVal.add(Field.createListMap(attemptVal));
      }

      LinkedHashMap resultVal = new LinkedHashMap();
      resultVal.put("sequenceNumber", Field.create(result.getSequenceNumber()));
      resultVal.put("shardId", Field.create(result.getShardId()));
      resultVal.put("successful", Field.create(result.isSuccessful()));
      resultVal.put("attempts", Field.create(attemptsVal));
      record.set(Field.createListMap(resultVal));
      return record;
   }
}
