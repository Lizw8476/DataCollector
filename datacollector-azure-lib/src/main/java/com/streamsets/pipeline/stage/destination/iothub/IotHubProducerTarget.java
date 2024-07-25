package com.streamsets.pipeline.stage.destination.iothub;

import com.google.common.collect.Lists;
import com.microsoft.azure.sdk.iot.device.DeviceClient;
import com.microsoft.azure.sdk.iot.device.IotHubClientProtocol;
import com.microsoft.azure.sdk.iot.device.IotHubStatusCode;
import com.microsoft.azure.sdk.iot.device.Message;
import com.microsoft.azure.sdk.iot.device.MessageSentCallback;
import com.microsoft.azure.sdk.iot.device.exceptions.IotHubClientException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IotHubProducerTarget extends BaseTarget implements MessageSentCallback {
   private static final Logger LOG = LoggerFactory.getLogger(IotHubProducerTarget.class);
   private static final String DATA_FORMAT_CONFIG_PREFIX = "commonConf.dataFormatConfig.";
   private static final String CONNECTION_STRING_TEMPLATE = "HostName={}.azure-devices.net;DeviceId={};SharedAccessKey={}";
   private IotHubProducerConfigBean producerConfigBean;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private DeviceClient iotHubClient;

   IotHubProducerTarget(IotHubProducerConfigBean producerConfigBean) {
      this.producerConfigBean = producerConfigBean;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.producerConfigBean.dataGeneratorFormatConfig.init(this.getContext(), this.producerConfigBean.dataFormat, Groups.IOT_HUB.name(), "commonConf.dataFormatConfig.", issues);
      this.generatorFactory = this.producerConfigBean.dataGeneratorFormatConfig.getDataGeneratorFactory();
      if (issues.isEmpty()) {
         try {
            String connString = Utils.format("HostName={}.azure-devices.net;DeviceId={};SharedAccessKey={}", new Object[]{this.producerConfigBean.iotHubName, this.producerConfigBean.deviceId, this.producerConfigBean.sasKey.get()});
            this.iotHubClient = new DeviceClient(connString, IotHubClientProtocol.MQTT);
            this.iotHubClient.open(true);
         } catch (Exception var3) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.IOT_HUB.toString(), "producerConf.iotHubName", Errors.IOT_HUB_02, new Object[]{var3.getMessage()}));
         }
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      try {
         this.iotHubClient.open(true);
         List records = Lists.newArrayList(batch.getRecords());
         CountDownLatch countDownLatch = new CountDownLatch(records.size());
         Iterator var4 = records.iterator();

         while(var4.hasNext()) {
            Record record = (Record)var4.next();
            ByteArrayOutputStream byteBufferOutputStream = new ByteArrayOutputStream();

            try {
               DataGenerator dataGenerator = this.generatorFactory.getGenerator(byteBufferOutputStream);

               try {
                  dataGenerator.write(record);
                  dataGenerator.flush();
                  dataGenerator.close();
                  Message message = new Message(byteBufferOutputStream.toByteArray());
                  this.iotHubClient.sendEventAsync(message, this, new MessageContext(record, countDownLatch));
               } catch (Throwable var22) {
                  if (dataGenerator != null) {
                     try {
                        dataGenerator.close();
                     } catch (Throwable var21) {
                        var22.addSuppressed(var21);
                     }
                  }

                  throw var22;
               }

               if (dataGenerator != null) {
                  dataGenerator.close();
               }
            } catch (Exception var23) {
               LOG.error(Errors.IOT_HUB_00.getMessage(), var23.toString(), var23);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.IOT_HUB_00, new Object[]{var23.getMessage()}));
            }
         }

         countDownLatch.await(this.producerConfigBean.maxRequestCompletionSecs, TimeUnit.SECONDS);
      } catch (Exception var24) {
         LOG.error(Errors.IOT_HUB_00.getMessage(), var24.toString(), var24);
         this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), throwStageException(var24));
      } finally {
         try {
            this.iotHubClient.close();
         } catch (Exception var20) {
            LOG.error(Errors.IOT_HUB_03.getMessage(), var20, var20);
         }

      }

   }

   private static StageException throwStageException(Exception e) {
      if (e instanceof RuntimeException) {
         Throwable cause = e.getCause();
         if (cause != null) {
            return new StageException(Errors.IOT_HUB_00, new Object[]{cause, cause});
         }
      } else if (e instanceof StageException) {
         return (StageException)e;
      }

      return new StageException(Errors.IOT_HUB_00, new Object[]{e, e});
   }

   public void destroy() {
      if (this.iotHubClient != null) {
         try {
            this.iotHubClient.close();
         } catch (Exception var2) {
            LOG.error(Errors.IOT_HUB_01.getMessage(), var2, var2);
         }
      }

      super.destroy();
   }

   public void onMessageSent(Message message, IotHubClientException iotHubClientException, Object callbackContext) {
      MessageContext messageContext = (MessageContext)callbackContext;
      if (messageContext != null) {
         messageContext.getCountDownLatch().countDown();

         try {
            if (iotHubClientException.getStatusCode() != IotHubStatusCode.OK) {
               this.errorRecordHandler.onError(new OnRecordErrorException(messageContext.getRecord(), Errors.IOT_HUB_00, new Object[]{iotHubClientException.getStatusCode()}));
            }
         } catch (StageException var6) {
            LOG.error(Errors.IOT_HUB_04.getMessage(), var6, var6);
         }
      }

   }
}
