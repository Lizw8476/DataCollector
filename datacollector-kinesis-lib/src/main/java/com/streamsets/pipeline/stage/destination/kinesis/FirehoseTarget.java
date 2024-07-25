package com.streamsets.pipeline.stage.destination.kinesis;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.kinesisfirehose.AmazonKinesisFirehose;
import com.amazonaws.services.kinesisfirehose.AmazonKinesisFirehoseClientBuilder;
import com.amazonaws.services.kinesisfirehose.model.DeliveryStreamStatus;
import com.amazonaws.services.kinesisfirehose.model.DescribeDeliveryStreamRequest;
import com.amazonaws.services.kinesisfirehose.model.DescribeDeliveryStreamResult;
import com.amazonaws.services.kinesisfirehose.model.PutRecordBatchRequest;
import com.amazonaws.services.kinesisfirehose.model.PutRecordBatchResponseEntry;
import com.amazonaws.services.kinesisfirehose.model.PutRecordBatchResult;
import com.amazonaws.services.kinesisfirehose.model.ResourceNotFoundException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FirehoseTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(FirehoseTarget.class);
   private static final int MAX_RECORDS_PER_REQUEST = 500;
   private final FirehoseConfigBean conf;
   private ErrorRecordHandler errorRecordHandler;
   private DataGeneratorFactory generatorFactory;
   private AmazonKinesisFirehose firehoseClient;
   private long recordCounter = 0L;

   public FirehoseTarget(FirehoseConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (!issues.isEmpty()) {
         return issues;
      } else {
         this.conf.init(this.getContext(), issues);
         if (!issues.isEmpty()) {
            return issues;
         } else {
            this.generatorFactory = this.conf.dataFormatConfig.getDataGeneratorFactory();

            try {
               AmazonKinesisFirehoseClientBuilder builder = AmazonKinesisFirehoseClientBuilder.standard();
               Regions region = AWSUtil.getRegion(this.conf.connection.region, this.conf.connection.endpoint);
               if (region == null) {
                  builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.conf.connection.endpoint, null));
               } else {
                  builder.withRegion(region);
               }

               this.firehoseClient = (AmazonKinesisFirehose)((AmazonKinesisFirehoseClientBuilder)builder.withCredentials(AWSKinesisUtil.getCredentialsProvider(this.conf.connection.awsConfig, this.getContext(), region, this.conf.connection.endpoint))).build();
               DescribeDeliveryStreamResult describeResult = this.firehoseClient.describeDeliveryStream((new DescribeDeliveryStreamRequest()).withDeliveryStreamName(this.conf.streamName));
               String streamStatus = describeResult.getDeliveryStreamDescription().getDeliveryStreamStatus();
               if (!DeliveryStreamStatus.ACTIVE.name().equals(streamStatus)) {
                  issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.streamName", Errors.KINESIS_20, new Object[]{this.conf.streamName}));
               }
            } catch (ResourceNotFoundException var6) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.streamName", Errors.KINESIS_21, new Object[]{this.conf.streamName, var6.toString()}));
            } catch (AmazonServiceException var7) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.streamName", Errors.KINESIS_22, new Object[]{var7.toString()}));
            }

            return issues;
         }
      }
   }

   public void write(Batch batch) {
      List records = new ArrayList(500);
      List sdcRecords = new ArrayList(500);
      Iterator batchIterator = batch.getRecords();

      while(batchIterator.hasNext()) {
         Record record = (Record)batchIterator.next();
         sdcRecords.add(record);
         ByteArrayOutputStream bytes = new ByteArrayOutputStream(this.conf.maxRecordSize * 1024);

         try {
            DataGenerator generator = this.generatorFactory.getGenerator(bytes);
            generator.write(record);
            generator.close();
            ByteBuffer data = ByteBuffer.wrap(bytes.toByteArray());
            com.amazonaws.services.kinesisfirehose.model.Record firehoseRecord = new com.amazonaws.services.kinesisfirehose.model.Record();
            firehoseRecord.setData(data);
            records.add(firehoseRecord);
            if (records.size() == 500) {
               this.flush(records, sdcRecords);
            }
         } catch (IOException var10) {
            LOG.error(Errors.KINESIS_05.getMessage(), new Object[]{record, var10.toString(), var10});
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KINESIS_05, new Object[]{record, var10.toString(), var10}));
         }
      }

      this.flush(records, sdcRecords);
   }

   private void flush(List records, List sdcRecords) throws StageException {
      if (!records.isEmpty()) {
         PutRecordBatchRequest batchRequest = (new PutRecordBatchRequest()).withDeliveryStreamName(this.conf.streamName).withRecords(records);
         PutRecordBatchResult result = this.firehoseClient.putRecordBatch(batchRequest);
         int numFailed = result.getFailedPutCount();
         if (numFailed != 0) {
            List responses = result.getRequestResponses();

            for(int i = 0; i < responses.size(); ++i) {
               PutRecordBatchResponseEntry response = (PutRecordBatchResponseEntry)responses.get(i);
               if (response.getErrorCode() != null) {
                  LOG.error(Errors.KINESIS_05.getMessage(), sdcRecords.get(i), response.getErrorMessage());
                  this.errorRecordHandler.onError(new OnRecordErrorException((Record)sdcRecords.get(i), Errors.KINESIS_05, new Object[]{sdcRecords.get(i), response.getErrorMessage()}));
               }
            }
         }

         this.recordCounter += (long)records.size();
         records.clear();
         sdcRecords.clear();
      }
   }

   public void destroy() {
      super.destroy();
      LOG.info("Wrote {} records.", this.recordCounter);
   }
}
