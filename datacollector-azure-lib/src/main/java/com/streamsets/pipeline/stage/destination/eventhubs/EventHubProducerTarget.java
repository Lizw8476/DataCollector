package com.streamsets.pipeline.stage.destination.eventhubs;

import com.google.common.collect.Lists;
import com.microsoft.azure.eventhubs.EventData;
import com.microsoft.azure.eventhubs.EventHubClient;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.eventhubs.Errors;
import com.streamsets.pipeline.lib.eventhubs.EventHubCommon;
import com.streamsets.pipeline.lib.eventhubs.EventHubConfigBean;
import com.streamsets.pipeline.lib.eventhubs.Groups;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventHubProducerTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(EventHubProducerTarget.class);
   private static final String DATA_FORMAT_CONFIG_PREFIX = "commonConf.dataFormatConfig.";
   private EventHubProducerConfigBean producerConfigBean;
   private EventHubCommon eventHubCommon;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private EventHubClient eventHubClient = null;

   EventHubProducerTarget(EventHubConfigBean commonConf, EventHubProducerConfigBean producerConfigBean) {
      this.producerConfigBean = producerConfigBean;
      this.eventHubCommon = new EventHubCommon(commonConf);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.producerConfigBean.dataGeneratorFormatConfig.init(this.getContext(), this.producerConfigBean.dataFormat, Groups.EVENT_HUB.name(), "commonConf.dataFormatConfig.", issues);
      this.generatorFactory = this.producerConfigBean.dataGeneratorFormatConfig.getDataGeneratorFactory();
      if (issues.size() == 0) {
         try {
            this.eventHubClient = this.eventHubCommon.createEventHubClient("event-hub-producer-pool-%d");
         } catch (Exception var3) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.EVENT_HUB.toString(), "commonConf.namespaceName", Errors.EVENT_HUB_02, new Object[]{var3.getMessage()}));
         }
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      try {
         Iterator records = batch.getRecords();
         List eventDataList = new ArrayList();

         while(records.hasNext()) {
            Record record = (Record)records.next();
            ByteArrayOutputStream byteBufferOutputStream = new ByteArrayOutputStream();

            try {
               DataGenerator dataGenerator = this.generatorFactory.getGenerator(byteBufferOutputStream);

               try {
                  dataGenerator.write(record);
                  dataGenerator.flush();
                  dataGenerator.close();
                  eventDataList.add(EventData.create(byteBufferOutputStream.toByteArray()));
               } catch (Throwable var10) {
                  if (dataGenerator != null) {
                     try {
                        dataGenerator.close();
                     } catch (Throwable var9) {
                        var10.addSuppressed(var9);
                     }
                  }

                  throw var10;
               }

               if (dataGenerator != null) {
                  dataGenerator.close();
               }
            } catch (Exception var11) {
               LOG.error(Errors.EVENT_HUB_00.getMessage(), var11.toString(), var11);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.EVENT_HUB_00, new Object[]{var11.getMessage()}));
            }
         }

         if (!eventDataList.isEmpty()) {
            this.eventHubClient.sendSync(eventDataList);
         }
      } catch (Exception var12) {
         LOG.error(Errors.EVENT_HUB_00.getMessage(), var12.toString(), var12);
         this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), throwStageException(var12));
      }

   }

   private static StageException throwStageException(Exception e) {
      if (e instanceof RuntimeException) {
         Throwable cause = e.getCause();
         if (cause != null) {
            return new StageException(Errors.EVENT_HUB_00, new Object[]{cause, cause});
         }
      } else if (e instanceof StageException) {
         return (StageException)e;
      }

      return new StageException(Errors.EVENT_HUB_00, new Object[]{e, e});
   }

   public void destroy() {
      if (this.eventHubClient != null) {
         try {
            this.eventHubClient.close();
         } catch (Exception var3) {
            LOG.error(Errors.EVENT_HUB_01.getMessage(), var3.toString(), var3);
         }
      }

      if (this.eventHubCommon != null) {
         try {
            this.eventHubCommon.close();
         } catch (Exception var2) {
            LOG.error(Errors.EVENT_HUB_01.getMessage(), var2.toString(), var2);
         }
      }

      super.destroy();
   }
}
