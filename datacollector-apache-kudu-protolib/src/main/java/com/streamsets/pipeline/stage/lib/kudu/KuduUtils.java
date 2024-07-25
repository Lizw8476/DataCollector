package com.streamsets.pipeline.stage.lib.kudu;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.nio.ByteBuffer;
import java.util.Date;
import org.apache.kudu.Type;
import org.apache.kudu.client.RowResult;

public class KuduUtils {
   public static Field.Type convertFromKuduType(Type kuduType) {
      switch (kuduType) {
         case BINARY:
            return com.streamsets.pipeline.api.Field.Type.BYTE_ARRAY;
         case BOOL:
            return com.streamsets.pipeline.api.Field.Type.BOOLEAN;
         case DOUBLE:
            return com.streamsets.pipeline.api.Field.Type.DOUBLE;
         case FLOAT:
            return com.streamsets.pipeline.api.Field.Type.FLOAT;
         case INT8:
            return com.streamsets.pipeline.api.Field.Type.BYTE;
         case INT16:
            return com.streamsets.pipeline.api.Field.Type.SHORT;
         case INT32:
            return com.streamsets.pipeline.api.Field.Type.INTEGER;
         case INT64:
            return com.streamsets.pipeline.api.Field.Type.LONG;
         case STRING:
            return com.streamsets.pipeline.api.Field.Type.STRING;
         case UNIXTIME_MICROS:
            return com.streamsets.pipeline.api.Field.Type.DATETIME;
         default:
            if ("DECIMAL".equals(kuduType.name())) {
               return com.streamsets.pipeline.api.Field.Type.DECIMAL;
            } else {
               throw new UnsupportedOperationException("Unknown data type: " + kuduType.getName());
            }
      }
   }

   public static Field createField(RowResult result, String fieldName, Type type) throws StageException {
      switch (type) {
         case BINARY:
            try {
               ByteBuffer bBuffer = result.getBinary(fieldName);
               byte[] bArray = new byte[bBuffer.remaining()];
               bBuffer.get(bArray);
               return Field.create(com.streamsets.pipeline.api.Field.Type.BYTE_ARRAY, bArray);
            } catch (IllegalArgumentException var5) {
               throw new OnRecordErrorException(Errors.KUDU_35, new Object[]{fieldName});
            }
         case BOOL:
            return Field.create(com.streamsets.pipeline.api.Field.Type.BOOLEAN, result.getBoolean(fieldName));
         case DOUBLE:
            return Field.create(com.streamsets.pipeline.api.Field.Type.DOUBLE, result.getDouble(fieldName));
         case FLOAT:
            return Field.create(com.streamsets.pipeline.api.Field.Type.FLOAT, result.getFloat(fieldName));
         case INT8:
            return Field.create(com.streamsets.pipeline.api.Field.Type.BYTE, result.getByte(fieldName));
         case INT16:
            return Field.create(com.streamsets.pipeline.api.Field.Type.SHORT, result.getShort(fieldName));
         case INT32:
            return Field.create(com.streamsets.pipeline.api.Field.Type.INTEGER, result.getInt(fieldName));
         case INT64:
            return Field.create(com.streamsets.pipeline.api.Field.Type.LONG, result.getLong(fieldName));
         case STRING:
            return Field.create(com.streamsets.pipeline.api.Field.Type.STRING, result.getString(fieldName));
         case UNIXTIME_MICROS:
            return Field.create(com.streamsets.pipeline.api.Field.Type.DATETIME, new Date(result.getLong(fieldName) / 1000L));
         default:
            if ("DECIMAL".equals(type.name())) {
               return Field.create(com.streamsets.pipeline.api.Field.Type.DECIMAL, result.getDecimal(fieldName));
            } else {
               throw new StageException(Errors.KUDU_10, new Object[]{fieldName, type.getName()});
            }
      }
   }
}
