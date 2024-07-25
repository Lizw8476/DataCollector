package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.ReturnListener;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.rabbitmq.common.RabbitCxnManager;
import com.streamsets.pipeline.lib.rabbitmq.common.RabbitUtil;
import com.streamsets.pipeline.lib.rabbitmq.config.Errors;
import com.streamsets.pipeline.lib.rabbitmq.config.RabbitExchangeConfigBean;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RabbitTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(RabbitTarget.class);
   private RabbitTargetConfigBean conf = null;
   private DataGeneratorFactory generatorFactory = null;
   private RabbitCxnManager rabbitCxnManager = new RabbitCxnManager();
   private AMQP.BasicProperties.Builder builder = new AMQP.BasicProperties.Builder();
   private ErrorRecordHandler errorRecordHandler = null;

   public RabbitTarget(RabbitTargetConfigBean conf) {
      this.conf = conf;
   }

   public List init() {
      List issues = super.init();
      if (this.conf.basicPropertiesConfig.setAMQPMessageProperties) {
         RabbitUtil.buildBasicProperties(this.conf.basicPropertiesConfig, this.getContext(), this.builder, issues);
      }

      RabbitUtil.initRabbitStage(this.getContext(), this.conf, this.conf.dataFormat, this.conf.dataFormatConfig, this.rabbitCxnManager, issues);
      if (issues.isEmpty()) {
         this.rabbitCxnManager.getChannel().addReturnListener(new ReturnListener() {
            public void handleReturn(int replyCode, String replyText, String exchange, String routingKey, AMQP.BasicProperties properties, byte[] body) throws IOException {
               RabbitTarget.LOG.error(Errors.RABBITMQ_08.getMessage(), new Object[]{replyCode, replyText, exchange, routingKey});
               ((Target.Context)RabbitTarget.this.getContext()).reportError(Errors.RABBITMQ_08, new Object[]{replyCode, replyText, exchange, routingKey});
            }
         });
         this.generatorFactory = this.conf.dataFormatConfig.getDataGeneratorFactory();
         this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      ByteArrayOutputStream baos = new ByteArrayOutputStream();

      try {
         DataGenerator generator;
         if (this.conf.singleMessagePerBatch) {
            baos.reset();
            generator = this.generatorFactory.getGenerator(baos);

            while(records.hasNext()) {
               this.writeRecord(generator, (Record)records.next());
            }

            generator.close();
            this.handleDelivery(baos.toByteArray());
         } else {
            while(records.hasNext()) {
               baos.reset();
               generator = this.generatorFactory.getGenerator(baos);
               this.writeRecord(generator, (Record)records.next());
               generator.close();
               this.handleDelivery(baos.toByteArray());
            }
         }

      } catch (IOException var5) {
         LOG.error("Failed to write Records: ", var5);
         throw new StageException(Errors.RABBITMQ_02, new Object[]{var5.toString()});
      }
   }

   private void handleDelivery(byte[] data) throws IOException {
      RabbitExchangeConfigBean exchange;
      AMQP.BasicProperties properties;
      for(Iterator var2 = this.conf.exchanges.iterator(); var2.hasNext(); this.rabbitCxnManager.getChannel().basicPublish(exchange.name, exchange.routingKey.isEmpty() ? this.conf.queue.name : exchange.routingKey, this.conf.mandatory, properties, data)) {
         exchange = (RabbitExchangeConfigBean)var2.next();
         properties = null;
         if (this.conf.basicPropertiesConfig.setAMQPMessageProperties) {
            if (this.conf.basicPropertiesConfig.setCurrentTime) {
               this.builder.timestamp(new Date(System.currentTimeMillis()));
            }

            properties = this.builder.build();
         }
      }

   }

   private void writeRecord(DataGenerator generator, Record record) throws StageException {
      try {
         generator.write(record);
      } catch (IOException var4) {
         LOG.error("Record Write error", var4);
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.RABBITMQ_07, new Object[]{var4.toString(), var4}));
      }

   }

   public void destroy() {
      try {
         this.rabbitCxnManager.close();
      } catch (TimeoutException | IOException var2) {
         LOG.warn("Error while closing channel/connection: {}", var2.toString(), var2);
      }

      super.destroy();
   }

   public boolean isConnected() {
      return this.rabbitCxnManager.checkConnected();
   }
}
