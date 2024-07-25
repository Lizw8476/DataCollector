package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.lib.jms.config.JmsErrors;
import com.streamsets.pipeline.stage.origin.lib.MessageConfig;
import com.streamsets.pipeline.support.service.ServicesUtil;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.UnsupportedEncodingException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import javax.jms.BytesMessage;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.TextMessage;

public class JmsMessageConverterImpl implements JmsMessageConverter {
   private DataFormatParserService parserService;
   private final MessageConfig messageConfig;
   private final JmsSourceConfig jmsSourceConfig;

   public JmsMessageConverterImpl(MessageConfig messageConfig, JmsSourceConfig jmsSourceConfig) {
      this.messageConfig = messageConfig;
      this.jmsSourceConfig = jmsSourceConfig;
   }

   public List init(Source.Context context) {
      this.parserService = (DataFormatParserService)context.getService(DataFormatParserService.class);
      return Collections.emptyList();
   }

   public int convert(BatchMaker batchMaker, Source.Context context, String messageId, Message message) {
      byte[] payload = null;
      Record record;
      if (message instanceof TextMessage) {
         TextMessage textMessage = (TextMessage)message;

         try {
            payload = textMessage.getText().getBytes(this.parserService.getCharset());
         } catch (UnsupportedEncodingException | JMSException var15) {
            record = context.createRecord(messageId);
            record.set(Field.create(this.attemptSerializationUnderErrorCondition(messageId, message, var15)));
            this.handleException(context, messageId, var15);
         }
      } else if (message instanceof BytesMessage) {
         BytesMessage bytesMessage = (BytesMessage)message;

         try {
            long length = bytesMessage.getBodyLength();
            if (length > 0L) {
               if (length > 2147483647L) {
                  throw new JMSException("Unable to process message of size " + length);
               }

               payload = new byte[(int)length];
               int count = bytesMessage.readBytes(payload);
               if ((long)count != length) {
                  throw new JMSException("Unable to read full message. Read " + count + " of total " + length);
               }
            }
         } catch (JMSException var14) {
            record = context.createRecord(messageId);
            record.set(Field.create(this.attemptSerializationUnderErrorCondition(messageId, message, var14)));
            this.handleException(context, messageId, var14);
         }
      } else {
         StageException ex = new StageException(JmsErrors.JMS_10, new Object[]{message.getClass().getName()});
         Record record = context.createRecord(messageId);
         record.set(Field.create(this.attemptSerializationUnderErrorCondition(messageId, message, ex)));
         this.handleException(context, messageId, ex);
      }

      int count = 0;
      if (payload != null) {
         try {
            for(Iterator var21 = ServicesUtil.parseAll(context, context, this.messageConfig.produceSingleRecordPerMessage, messageId, payload).iterator(); var21.hasNext(); ++count) {
               record = (Record)var21.next();
               Record.Header header = record.getHeader();
               Enumeration propertyNames = message.getPropertyNames();

               String jmsMessageId;
               String jmsCorrelationId;
               while(propertyNames.hasMoreElements()) {
                  jmsMessageId = this.jmsSourceConfig.prefixAllHeaders ? "jms.header." : "";
                  jmsCorrelationId = String.valueOf(propertyNames.nextElement());
                  String value = message.getStringProperty(jmsCorrelationId);
                  header.setAttribute(jmsMessageId.concat(jmsCorrelationId), value == null ? "" : value);
               }

               jmsMessageId = message.getJMSMessageID();
               header.setAttribute("jms.header.messageId", jmsMessageId == null ? "" : jmsMessageId);
               header.setAttribute("jms.header.timestamp", Long.toString(message.getJMSTimestamp()));
               jmsCorrelationId = message.getJMSCorrelationID();
               header.setAttribute("jms.header.correlationId", jmsCorrelationId == null ? "" : jmsCorrelationId);
               header.setAttribute("jms.header.deliveryMode", Integer.toString(message.getJMSDeliveryMode()));
               header.setAttribute("jms.header.redelivered", Boolean.toString(message.getJMSRedelivered()));
               header.setAttribute("jms.header.type", Boolean.toString(message.getJMSRedelivered()));
               header.setAttribute("jms.header.expiration", Long.toString(message.getJMSExpiration()));
               header.setAttribute("jms.header.priority", Integer.toString(message.getJMSPriority()));
               batchMaker.addRecord(record, new String[0]);
            }
         } catch (StageException | JMSException var16) {
            record = context.createRecord(messageId);
            record.set(Field.create(payload));
            this.handleException(context, messageId, var16);
         }
      }

      return count;
   }

   private byte[] attemptSerializationUnderErrorCondition(String messageId, Message message, Exception originalEx) {
      try {
         ByteArrayOutputStream bos = new ByteArrayOutputStream();

         byte[] var6;
         try {
            ObjectOutputStream out = new ObjectOutputStream(bos);

            try {
               out.writeObject(message);
               var6 = bos.toByteArray();
            } catch (Throwable var10) {
               try {
                  out.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }

               throw var10;
            }

            out.close();
         } catch (Throwable var11) {
            try {
               bos.close();
            } catch (Throwable var8) {
               var11.addSuppressed(var8);
            }

            throw var11;
         }

         bos.close();
         return var6;
      } catch (IOException var12) {
         throw new StageException(JmsErrors.JMS_20, new Object[]{originalEx.toString(), var12.toString(), messageId, message.getClass().getName(), var12});
      }
   }

   private void handleException(Source.Context context, String messageId, Exception ex) {
      switch (context.getOnErrorRecord()) {
         case TO_ERROR:
            context.reportError(JmsErrors.JMS_21, new Object[]{messageId, ex.toString(), ex});
         case DISCARD:
            return;
         case STOP_PIPELINE:
            if (ex instanceof StageException) {
               throw (StageException)ex;
            }

            throw new StageException(JmsErrors.JMS_21, new Object[]{messageId, ex.toString(), ex});
         default:
            throw new IllegalStateException(Utils.format("Unknown On Error Value '{}'", new Object[]{context.getOnErrorRecord(), ex}));
      }
   }
}
