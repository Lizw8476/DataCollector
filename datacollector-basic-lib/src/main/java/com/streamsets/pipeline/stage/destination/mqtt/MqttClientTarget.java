package com.streamsets.pipeline.stage.destination.mqtt;

import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.mqtt.Errors;
import com.streamsets.pipeline.lib.mqtt.Groups;
import com.streamsets.pipeline.lib.mqtt.MqttClientCommon;
import com.streamsets.pipeline.lib.mqtt.MqttClientConfigBean;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MqttClientTarget extends BaseTarget implements MqttCallback {
   private static final Logger LOG = LoggerFactory.getLogger(MqttClientTarget.class);
   private final MqttClientConfigBean commonConf;
   private final MqttClientTargetConfigBean publisherConf;
   private final MqttClientCommon mqttClientCommon;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private MqttClient mqttClient = null;
   private ELEval topicEval;
   private ELVars topicVars;
   private Set allowedTopics;
   private boolean allowAllTopics;

   MqttClientTarget(MqttClientConfigBean commonConf, MqttClientTargetConfigBean publisherConf) {
      this.commonConf = commonConf;
      this.publisherConf = publisherConf;
      this.mqttClientCommon = new MqttClientCommon(this.commonConf);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (issues.size() == 0) {
         this.publisherConf.dataGeneratorFormatConfig.init(this.getContext(), this.publisherConf.dataFormat, Groups.MQTT.name(), "conf.dataFormatConfig.", issues);
         this.generatorFactory = this.publisherConf.dataGeneratorFormatConfig.getDataGeneratorFactory();

         try {
            this.mqttClientCommon.init(this.getContext(), issues);
            this.mqttClient = this.mqttClientCommon.createMqttClient(this);
         } catch (StageException | MqttException var3) {
            throw new RuntimeException(new StageException(Errors.MQTT_04, new Object[]{var3, var3}));
         }

         this.allowedTopics = new HashSet();
         this.allowAllTopics = false;
         if (this.publisherConf.runtimeTopicResolution) {
            if (this.publisherConf.topicExpression == null || this.publisherConf.topicExpression.trim().isEmpty()) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.MQTT.name(), "publisherConf.topicExpression", Errors.MQTT_05, new Object[0]));
            }

            this.validateTopicExpression(this.getContext(), issues);
            this.validateTopicWhiteList(this.getContext(), issues);
         }
      }

      return issues;
   }

   private void validateTopicExpression(Stage.Context context, List issues) {
      this.topicEval = context.createELEval("topicExpression");
      this.topicVars = context.createELVars();
      ELUtils.validateExpression(this.publisherConf.topicExpression, context, Groups.MQTT.name(), "publisherConf.topicExpression", Errors.MQTT_06, issues);
   }

   private void validateTopicWhiteList(Stage.Context context, List issues) {
      if (StringUtils.isEmpty(this.publisherConf.topicWhiteList)) {
         issues.add(context.createConfigIssue(Groups.MQTT.name(), "publisherConf.topicWhiteList", Errors.MQTT_07, new Object[0]));
      } else if ("*".equals(this.publisherConf.topicWhiteList)) {
         this.allowAllTopics = true;
      } else {
         String[] topics = this.publisherConf.topicWhiteList.split(",");
         String[] var4 = topics;
         int var5 = topics.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            String t = var4[var6];
            this.allowedTopics.add(t.trim());
         }
      }

   }

   String getTopic(Record record) throws StageException {
      String result = this.publisherConf.topic;
      if (this.publisherConf.runtimeTopicResolution) {
         RecordEL.setRecordInContext(this.topicVars, record);

         try {
            result = (String)this.topicEval.eval(this.topicVars, this.publisherConf.topicExpression, String.class);
            if (StringUtils.isEmpty(result)) {
               throw new StageException(Errors.MQTT_08, new Object[]{this.publisherConf.topicExpression, record.getHeader().getSourceId()});
            }

            if (!this.allowedTopics.contains(result) && !this.allowAllTopics) {
               throw new StageException(Errors.MQTT_09, new Object[]{result, record.getHeader().getSourceId()});
            }
         } catch (ELEvalException var4) {
            throw new StageException(Errors.MQTT_10, new Object[]{this.publisherConf.topicExpression, record.getHeader().getSourceId(), var4.toString()});
         }
      }

      return result;
   }

   public void write(Batch batch) throws StageException {
      try {
         if (!this.mqttClient.isConnected()) {
            this.mqttClient = this.mqttClientCommon.createMqttClient(this);
         }

         Iterator records = batch.getRecords();

         while(records.hasNext()) {
            Record record = (Record)records.next();
            ByteArrayOutputStream byteBufferOutputStream = new ByteArrayOutputStream();

            try {
               DataGenerator dataGenerator = this.generatorFactory.getGenerator(byteBufferOutputStream);

               try {
                  dataGenerator.write(record);
                  dataGenerator.flush();
                  MqttMessage message = new MqttMessage(byteBufferOutputStream.toByteArray());
                  message.setQos(this.commonConf.qos.getValue());
                  message.setRetained(this.publisherConf.retained);
                  this.mqttClient.publish(this.getTopic(record), message);
               } catch (Throwable var9) {
                  if (dataGenerator != null) {
                     try {
                        dataGenerator.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (dataGenerator != null) {
                  dataGenerator.close();
               }
            } catch (Exception var10) {
               LOG.error(Errors.MQTT_01.getMessage(), var10.toString(), var10);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.MQTT_01, new Object[]{var10.getMessage()}));
            }
         }
      } catch (Exception var11) {
         LOG.error(Errors.MQTT_01.getMessage(), var11.toString(), var11);
         this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), throwStageException(var11));
      }

   }

   private static StageException throwStageException(Exception e) {
      if (e instanceof RuntimeException) {
         Throwable cause = e.getCause();
         if (cause != null) {
            return new StageException(Errors.MQTT_01, new Object[]{cause, cause});
         }
      } else if (e instanceof StageException) {
         return (StageException)e;
      }

      return new StageException(Errors.MQTT_01, new Object[]{e, e});
   }

   public void destroy() {
      super.destroy();
      if (this.mqttClient != null) {
         try {
            this.mqttClient.disconnect();
         } catch (MqttException var2) {
            LOG.error(Errors.MQTT_03.getMessage(), var2.toString(), var2);
         }
      }

   }

   public void connectionLost(Throwable cause) {
      throw new RuntimeException(new StageException(Errors.MQTT_00, new Object[]{cause, cause}));
   }

   public void messageArrived(String topic, MqttMessage message) {
   }

   public void deliveryComplete(IMqttDeliveryToken token) {
   }
}
