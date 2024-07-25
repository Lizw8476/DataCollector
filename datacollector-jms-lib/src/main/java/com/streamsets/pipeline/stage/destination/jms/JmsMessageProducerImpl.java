package com.streamsets.pipeline.stage.destination.jms;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.jms.config.JmsErrors;
import com.streamsets.pipeline.lib.jms.config.JmsGroups;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import javax.jms.BytesMessage;
import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.Destination;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageProducer;
import javax.jms.Session;
import javax.naming.InitialContext;
import javax.naming.NameNotFoundException;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JmsMessageProducerImpl implements JmsMessageProducer {
   private static final Logger LOG = LoggerFactory.getLogger(JmsMessageProducerImpl.class);
   private static final String CONN_FACTORY_CONFIG_NAME = "jmsTargetConfig.connectionFactory";
   private final InitialContext initialContext;
   private final ConnectionFactory connectionFactory;
   private final JmsTargetConfig jmsTargetConfig;
   private final Stage.Context context;
   private final DataFormatGeneratorService generatorService;
   private ELEval destinationEval;
   private ErrorRecordHandler errorHandler;
   private Connection connection;
   private Session session;
   private Destination destination;
   private LoadingCache messageProducers;

   public JmsMessageProducerImpl(InitialContext initialContext, ConnectionFactory connectionFactory, JmsTargetConfig jmsTargetConfig, Stage.Context context) {
      this.initialContext = initialContext;
      this.connectionFactory = connectionFactory;
      this.jmsTargetConfig = jmsTargetConfig;
      this.context = context;
      this.generatorService = (DataFormatGeneratorService)context.getService(DataFormatGeneratorService.class);
   }

   public List init(Target.Context context) {
      List issues = new ArrayList();

      try {
         if (this.jmsTargetConfig.connection.useCredentials) {
            this.connection = this.connectionFactory.createConnection(this.jmsTargetConfig.connection.username.get(), this.jmsTargetConfig.connection.password.get());
         } else {
            this.connection = this.connectionFactory.createConnection();
         }
      } catch (StageException | JMSException var6) {
         if (this.jmsTargetConfig.connection.useCredentials) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsTargetConfig.connectionFactory", JmsErrors.JMS_03, new Object[]{this.connectionFactory.getClass().getName(), var6.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_03.getMessage(), new Object[]{this.connectionFactory.getClass().getName(), var6.toString()}), var6);
         } else {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsTargetConfig.connectionFactory", JmsErrors.JMS_02, new Object[]{this.connectionFactory.getClass().getName(), var6.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_02.getMessage(), new Object[]{this.connectionFactory.getClass().getName(), var6.toString()}), var6);
         }
      }

      if (issues.isEmpty()) {
         try {
            this.connection.start();
         } catch (JMSException var5) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsTargetConfig.connectionFactory", JmsErrors.JMS_04, new Object[]{var5.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_04.getMessage(), new Object[]{var5.toString()}), var5);
         }
      }

      if (issues.isEmpty()) {
         try {
            this.session = this.connection.createSession(true, 0);
         } catch (JMSException var4) {
            issues.add(context.createConfigIssue(JmsGroups.JMS.name(), "jmsTargetConfig.connectionFactory", JmsErrors.JMS_06, new Object[]{var4.toString()}));
            LOG.info(Utils.format(JmsErrors.JMS_06.getMessage(), new Object[]{var4.toString()}), var4);
         }
      }

      if (issues.isEmpty()) {
         this.messageProducers = CacheBuilder.newBuilder().expireAfterAccess(15L, TimeUnit.MINUTES).build(new CacheLoader() {
            public MessageProducer load(String key) throws Exception {
               switch (JmsMessageProducerImpl.this.jmsTargetConfig.destinationType) {
                  case UNKNOWN:
                     JmsMessageProducerImpl.this.destination = (Destination)JmsMessageProducerImpl.this.initialContext.lookup(key);
                     break;
                  case QUEUE:
                     JmsMessageProducerImpl.this.destination = JmsMessageProducerImpl.this.session.createQueue(key);
                     break;
                  case TOPIC:
                     JmsMessageProducerImpl.this.destination = JmsMessageProducerImpl.this.session.createTopic(key);
                     break;
                  default:
                     throw new IllegalArgumentException(Utils.format("Unknown destination type: {}", new Object[]{JmsMessageProducerImpl.this.jmsTargetConfig.destinationName}));
               }

               return JmsMessageProducerImpl.this.session.createProducer(JmsMessageProducerImpl.this.destination);
            }
         });
         this.destinationEval = context.createELEval("destinationName");
         this.errorHandler = new DefaultErrorRecordHandler(context);
      }

      return issues;
   }

   public int put(Batch batch) {
      Iterator records = batch.getRecords();
      ByteArrayOutputStream baos = new ByteArrayOutputStream();

      int count;
      for(count = 0; records.hasNext(); ++count) {
         baos.reset();
         Record record = (Record)records.next();

         try {
            DataGenerator generator = this.generatorService.getGenerator(baos);

            try {
               generator.write(record);
            } catch (Throwable var10) {
               if (generator != null) {
                  try {
                     generator.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (generator != null) {
               generator.close();
            }
         } catch (IOException var11) {
            LOG.error("Failed to write Records: ", var11);
            throw new StageException(JmsErrors.JMS_12, new Object[]{var11.getMessage(), var11});
         }

         this.handleDelivery(record, baos.toByteArray());
      }

      return count;
   }

   private void handleDelivery(Record record, byte[] payload) {
      String destinationName = null;

      try {
         Object message;
         if (this.generatorService.isPlainTextCompatible()) {
            message = this.session.createTextMessage(new String(payload, this.generatorService.getCharset()));
         } else {
            BytesMessage bytesMessage = this.session.createBytesMessage();
            bytesMessage.writeBytes(payload);
            message = bytesMessage;
         }

         if (this.jmsTargetConfig.includeHeaders) {
            this.addJMSSourceHeaders(record, (Message)message);
         }

         ELVars elVars = this.context.createELVars();
         RecordEL.setRecordInContext(elVars, record);
         destinationName = (String)this.destinationEval.eval(elVars, this.jmsTargetConfig.destinationName, String.class);
         ((MessageProducer)this.messageProducers.get(destinationName)).send((Message)message);
      } catch (JMSException var6) {
         LOG.error("Could not produce message: ", var6);
         throw new StageException(JmsErrors.JMS_13, new Object[]{var6.getMessage(), var6});
      } catch (UnsupportedEncodingException var7) {
         LOG.error("Unsupported charset: {}", this.generatorService.getCharset());
         throw new StageException(JmsErrors.JMS_22, new Object[]{this.generatorService.getCharset(), var7});
      } catch (ExecutionException var8) {
         if (!(var8.getCause() instanceof NameNotFoundException)) {
            LOG.error("Can't create producer: {}", var8.toString());
            throw new StageException(JmsErrors.JSM_14, new Object[]{var8.toString(), var8});
         }

         this.errorHandler.onError(new OnRecordErrorException(record, JmsErrors.JMS_05, new Object[]{destinationName, var8.getCause().toString()}));
      }

   }

   private void addJMSSourceHeaders(Record record, Message message) {
      Record.Header recordHeader = record.getHeader();
      Iterator var4 = recordHeader.getAttributeNames().iterator();

      while(var4.hasNext()) {
         String header = (String)var4.next();
         if (header.startsWith("jms.header.")) {
            try {
               message.setStringProperty(this.getHeaderName(header), recordHeader.getAttribute(header));
            } catch (JMSException var7) {
               LOG.warn("Failed to establish the record header: {}", var7.getMessage());
            }
         }
      }

   }

   private String getHeaderName(String header) {
      String headerName = header;
      if (this.jmsTargetConfig.removeHeaderPrefix) {
         headerName = StringUtils.removeStart(header, "jms.header.");
      }

      return headerName;
   }

   public void commit() {
      try {
         this.session.commit();
      } catch (JMSException var2) {
         throw new StageException(JmsErrors.JMS_08, new Object[]{var2.toString(), var2});
      }
   }

   public void rollback() {
      try {
         this.session.rollback();
      } catch (JMSException var2) {
         throw new StageException(JmsErrors.JMS_09, new Object[]{var2.toString(), var2});
      }
   }

   public void close() {
      if (this.session != null) {
         try {
            this.session.close();
         } catch (JMSException var3) {
            LOG.warn("Error closing session: {}", var3.getMessage());
         }
      }

      if (this.connection != null) {
         try {
            this.connection.close();
         } catch (JMSException var2) {
            LOG.warn("Error closing connection: {}", var2.getMessage());
         }
      }

   }
}
