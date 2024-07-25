package com.streamsets.pipeline.lib.kafka;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import com.streamsets.pipeline.stage.origin.kafka.KeyCaptureMode;
import java.io.IOException;
import java.util.Base64;
import java.util.EnumSet;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageKeyUtil {
   private static final Logger LOG = LoggerFactory.getLogger(MessageKeyUtil.class);
   public static final String AVRO_KEY_SCHEMA_HEADER = "avroKeySchema";

   public static void handleMessageKey(Object messageKey, KeyCaptureMode keyCaptureMode, Record targetRecord, String keyCaptureField, String keyCaptureAttribute) {
      if (messageKey != null) {
         MessageKeyResult result = new MessageKeyResult(messageKey, keyCaptureMode, targetRecord);
         EnumSet fieldModes = EnumSet.of(KeyCaptureMode.RECORD_FIELD, KeyCaptureMode.RECORD_HEADER_AND_FIELD);
         EnumSet headerModes = EnumSet.of(KeyCaptureMode.RECORD_HEADER, KeyCaptureMode.RECORD_HEADER_AND_FIELD);
         GenericRecord avroRecord = result.messageKeyRecord;
         if (fieldModes.contains(keyCaptureMode)) {
            if (result.messageKeyStr != null) {
               targetRecord.set(keyCaptureField, Field.create(result.messageKeyStr));
            } else if (result.messageKeyBytes != null) {
               targetRecord.set(keyCaptureField, Field.create(result.messageKeyBytes));
            } else if (avroRecord != null) {
               Field messageKeyField = AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).avroToSdcField(targetRecord, ((GenericData.Record)messageKey).getSchema(), messageKey, true);
               targetRecord.set(keyCaptureField, messageKeyField);
            }
         }

         if (headerModes.contains(keyCaptureMode)) {
            if (result.messageKeyStr != null) {
               targetRecord.getHeader().setAttribute(keyCaptureAttribute, result.messageKeyStr);
            } else if (result.messageKeyBytes != null) {
               targetRecord.getHeader().setAttribute(keyCaptureAttribute, Base64.getEncoder().encodeToString(result.messageKeyBytes));
            } else if (avroRecord != null) {
               byte[] encodedKey;
               try {
                  encodedKey = AvroTypeUtilInterface.getBinaryEncodedAvroRecord(avroRecord);
               } catch (IOException var11) {
                  throw new OnRecordErrorException(targetRecord, KafkaErrors.KAFKA_202, new Object[]{var11.getClass().getSimpleName(), var11.getMessage(), var11});
               }

               targetRecord.getHeader().setAttribute(keyCaptureAttribute, Base64.getEncoder().encodeToString(encodedKey));
               targetRecord.getHeader().setAttribute("avroKeySchema", avroRecord.getSchema().toString());
            }
         }
      }

   }

   private static class MessageKeyResult {
      private final Object messageKey;
      private final String messageKeyStr;
      private final byte[] messageKeyBytes;
      private final GenericRecord messageKeyRecord;

      private MessageKeyResult(Object messageKey, KeyCaptureMode keyCaptureMode, Record targetRecord) {
         Utils.checkNotNull(messageKey, "messageKey");
         this.messageKey = messageKey;
         if (messageKey instanceof String) {
            this.messageKeyStr = (String)messageKey;
            this.messageKeyBytes = null;
            this.messageKeyRecord = null;
         } else if (messageKey instanceof byte[]) {
            this.messageKeyStr = null;
            this.messageKeyBytes = (byte[])messageKey;
            this.messageKeyRecord = null;
         } else {
            if (!(messageKey instanceof GenericData.Record)) {
               throw new IllegalStateException(String.format("Unrecognized key type: %s", messageKey.getClass().getName()));
            }

            this.messageKeyStr = null;
            this.messageKeyBytes = null;
            this.messageKeyRecord = (GenericRecord)messageKey;
         }

      }

      // $FF: synthetic method
      MessageKeyResult(Object x0, KeyCaptureMode x1, Record x2, Object x3) {
         this(x0, x1, x2);
      }
   }
}
