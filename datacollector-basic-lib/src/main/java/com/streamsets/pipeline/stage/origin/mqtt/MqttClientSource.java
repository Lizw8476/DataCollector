package com.streamsets.pipeline.stage.origin.mqtt;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.lib.mqtt.Errors;
import com.streamsets.pipeline.lib.mqtt.MqttClientCommon;
import com.streamsets.pipeline.lib.mqtt.MqttClientConfigBean;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.origin.httpserver.Groups;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MqttClientSource implements PushSource, MqttCallback {
   private static final Logger LOG = LoggerFactory.getLogger(MqttClientSource.class);
   private static final String TOPIC_HEADER_NAME = "topic";
   private final MqttClientConfigBean commonConf;
   private final MqttClientSourceConfigBean subscriberConf;
   private final MqttClientCommon mqttClientCommon;
   private DataParserFactory parserFactory;
   private MqttClient mqttClient;
   private PushSource.Context context;
   private AtomicLong counter = new AtomicLong();
   private BlockingQueue errorQueue;
   private List errorList;
   private boolean connectionLostError = false;

   MqttClientSource(MqttClientConfigBean commonConf, MqttClientSourceConfigBean subscriberConf) {
      this.commonConf = commonConf;
      this.subscriberConf = subscriberConf;
      this.mqttClientCommon = new MqttClientCommon(this.commonConf);
   }

   public int getNumberOfThreads() {
      return 1;
   }

   public List init(Stage.Info info, PushSource.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.mqttClientCommon.init(context, issues);
      this.subscriberConf.dataFormatConfig.stringBuilderPoolSize = this.getNumberOfThreads();
      this.subscriberConf.dataFormatConfig.init(context, this.subscriberConf.dataFormat, Groups.DATA_FORMAT.name(), "dataFormatConfig", DataFormatConstants.MAX_OVERRUN_LIMIT, issues);
      this.parserFactory = this.subscriberConf.dataFormatConfig.getParserFactory();
      this.errorQueue = new ArrayBlockingQueue(100);
      this.errorList = new ArrayList(100);
      return issues;
   }

   public void produce(Map map, int i) throws StageException {
      try {
         this.initializeClient();

         while(!this.context.isStopped() && !this.connectionLostError) {
            this.dispatchHttpReceiverErrors(100L);
         }

      } catch (MqttException var4) {
         throw new StageException(Errors.MQTT_04, new Object[]{var4, var4});
      }
   }

   private void initializeClient() throws MqttException, StageException {
      this.connectionLostError = false;
      this.mqttClient = this.mqttClientCommon.createMqttClient(this);
      Iterator var1 = this.subscriberConf.topicFilters.iterator();

      while(var1.hasNext()) {
         String topicFilter = (String)var1.next();
         this.mqttClient.subscribe(topicFilter, this.commonConf.qos.getValue());
      }

   }

   private void dispatchHttpReceiverErrors(long intervalMillis) {
      if (intervalMillis > 0L) {
         try {
            Thread.sleep(intervalMillis);
         } catch (InterruptedException var5) {
         }
      }

      this.errorList.clear();
      this.errorQueue.drainTo(this.errorList);
      Iterator var3 = this.errorList.iterator();

      while(var3.hasNext()) {
         Exception exception = (Exception)var3.next();
         this.context.reportError(exception);
      }

   }

   public void destroy() {
      if (this.mqttClient != null) {
         try {
            this.mqttClient.disconnect();
         } catch (MqttException var2) {
            LOG.error(Errors.MQTT_03.getMessage(), var2.toString(), var2);
         }
      }

      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

   }

   public void connectionLost(Throwable throwable) {
      this.destroy();

      try {
         this.initializeClient();
      } catch (Exception var3) {
         this.errorQueue.offer(var3);
         LOG.warn("Error while reconnecting to MQTT: {}", var3.toString(), var3);
         this.connectionLostError = true;
      }

   }

   public void messageArrived(String topic, MqttMessage mqttMessage) throws Exception {
      String requestId = System.currentTimeMillis() + "." + this.counter.getAndIncrement();

      try {
         DataParser parser = this.parserFactory.getParser(requestId, mqttMessage.getPayload());

         try {
            this.process(topic, parser);
         } catch (Throwable var8) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (parser != null) {
            parser.close();
         }
      } catch (DataParserException var9) {
         this.errorQueue.offer(var9);
         LOG.warn("Error while processing request payload from: {}", var9.toString(), var9);
      }

   }

   private void process(String topic, DataParser parser) throws IOException, DataParserException {
      BatchContext batchContext = this.context.startBatch();
      List records = new ArrayList();

      for(Record parsedRecord = parser.parse(); parsedRecord != null; parsedRecord = parser.parse()) {
         parsedRecord.getHeader().setAttribute("topic", topic);
         records.add(parsedRecord);
      }

      Iterator var6 = records.iterator();

      while(var6.hasNext()) {
         Record record = (Record)var6.next();
         batchContext.getBatchMaker().addRecord(record, new String[0]);
      }

      this.context.processBatch(batchContext);
   }

   public void deliveryComplete(IMqttDeliveryToken iMqttDeliveryToken) {
   }
}
