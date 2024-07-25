package com.streamsets.pipeline.lib.util;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.avro.AvroErrors;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import org.apache.avro.Schema;
import org.apache.avro.file.DataFileWriter;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.DatumReader;
import org.apache.avro.io.DatumWriter;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.io.EncoderFactory;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public interface AvroTypeUtilInterface {
   Logger LOG = LoggerFactory.getLogger(AvroTypeUtilInterface.class);
   TimeZone localTimeZone = Calendar.getInstance().getTimeZone();
   long MILLIS_PER_DAY = TimeUnit.DAYS.toMillis(1L);
   String SCHEMA_PATH_SEPARATOR = ".";
   String LOGICAL_TYPE_ATTR_SCALE = "scale";
   String LOGICAL_TYPE_ATTR_PRECISION = "precision";
   String LOGICAL_TYPE = "logicalType";
   String LOGICAL_TYPE_DECIMAL = "decimal";
   String LOGICAL_TYPE_DATE = "date";
   String LOGICAL_TYPE_TIME_MILLIS = "time-millis";
   String LOGICAL_TYPE_TIME_MICROS = "time-micros";
   String LOGICAL_TYPE_TIMESTAMP_MILLIS = "timestamp-millis";
   String LOGICAL_TYPE_TIMESTAMP_MICROS = "timestamp-micros";
   @VisibleForTesting
   String AVRO_UNION_TYPE_INDEX_PREFIX = "avro.union.typeIndex.";
   String FIELD_ATTRIBUTE_TYPE = "avro.type";
   String FORWARD_SLASH = "/";

   static Schema parseSchema(String schema) {
      Schema.Parser parser = new Schema.Parser();
      parser.setValidate(true);

      try {
         parser.setValidateDefaults(true);
      } catch (NoSuchMethodError var3) {
         LOG.debug("Running old Avro version that doesn't have 'setValidateDefaults' method", var3);
      }

      return parser.parse(schema);
   }

   static long daysToMillis(int days) {
      long millisUtc = (long)days * MILLIS_PER_DAY;
      long tmp = millisUtc - (long)localTimeZone.getOffset(millisUtc);
      return millisUtc - (long)localTimeZone.getOffset(tmp);
   }

   static int millisToDays(long millisLocal) {
      long millisUtc = millisLocal + (long)localTimeZone.getOffset(millisLocal);
      int days;
      if (millisUtc >= 0L) {
         days = (int)(millisUtc / MILLIS_PER_DAY);
      } else {
         days = (int)((millisUtc - 86399999L) / MILLIS_PER_DAY);
      }

      return days;
   }

   static String getAvroSchemaFromHeader(Record record, String headerName) throws DataGeneratorException {
      String jsonSchema = record.getHeader().getAttribute(headerName);
      if (jsonSchema != null && !jsonSchema.isEmpty()) {
         return jsonSchema;
      } else {
         throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_03, new Object[]{record.getHeader().getSourceId()});
      }
   }

   Field avroToSdcField(Record var1, Schema var2, Object var3, boolean var4);

   Field avroToSdcField(Record var1, String var2, Schema var3, Object var4, boolean var5);

   Object sdcRecordToAvro(Record var1, Schema var2, Map var3) throws StageException, IOException;

   @VisibleForTesting
   Object sdcRecordToAvro(Record var1, Field var2, Schema var3, Map var4) throws StageException;

   static Field getFieldIfContained(Map valueAsMap, String name) {
      Field contained = null;
      Iterator var3 = valueAsMap.entrySet().iterator();

      while(true) {
         while(var3.hasNext()) {
            Map.Entry value = (Map.Entry)var3.next();
            if (valueAsMap.containsKey(name)) {
               contained = (Field)valueAsMap.get(name);
            } else if (((Field)value.getValue()).getType() == Type.MAP || ((Field)value.getValue()).getType() == Type.LIST_MAP) {
               contained = getFieldIfContained(((Field)value.getValue()).getValueAsMap(), name);
            }
         }

         return contained;
      }
   }

   @NotNull Object getJsonPropSafely(Schema var1, String var2);

   static Field.Type getFieldType(Schema schema) {
      String logicalType = schema.getProp("logicalType");
      if (logicalType != null && !logicalType.isEmpty()) {
         switch (logicalType) {
            case "decimal":
               return Type.DECIMAL;
            case "date":
               return Type.DATE;
            case "time-millis":
               return Type.TIME;
            case "time-micros":
               return Type.LONG;
            case "timestamp-millis":
               return Type.DATETIME;
            case "timestamp-micros":
               return Type.LONG;
         }
      }

      switch (schema.getType()) {
         case ARRAY:
            return Type.LIST;
         case BOOLEAN:
            return Type.BOOLEAN;
         case BYTES:
            return Type.BYTE_ARRAY;
         case DOUBLE:
            return Type.DOUBLE;
         case ENUM:
            return Type.STRING;
         case FIXED:
            return Type.BYTE_ARRAY;
         case FLOAT:
            return Type.FLOAT;
         case INT:
            return Type.INTEGER;
         case LONG:
            return Type.LONG;
         case MAP:
            return Type.MAP;
         case NULL:
            return Type.MAP;
         case RECORD:
            return Type.MAP;
         case STRING:
            return Type.STRING;
         default:
            throw new IllegalStateException(Utils.format("Unexpected schema type {}", new Object[]{schema.getType().getName()}));
      }
   }

   static Schema bestEffortResolve(Schema schema, Field field, Object value) {
      Schema match = null;
      Iterator var4 = schema.getTypes().iterator();

      while(var4.hasNext()) {
         Schema unionType = (Schema)var4.next();
         if (schemaMatch(unionType, field, value)) {
            match = unionType;
            if (field.getType() != Type.MAP && field.getType() != Type.LIST_MAP || field.getValueAsMap().containsKey(unionType.getName())) {
               break;
            }
         }
      }

      return match;
   }

   static boolean schemaMatch(Schema schema, Field field, Object value) {
      boolean match = false;
      switch (schema.getType()) {
         case ARRAY:
            if (field.getType() == Type.LIST) {
               match = true;
            }
            break;
         case BOOLEAN:
            if (field.getType() == Type.BOOLEAN) {
               match = true;
            }
            break;
         case BYTES:
         case FIXED:
            if (field.getType() == Type.BYTE_ARRAY) {
               match = true;
            }
            break;
         case DOUBLE:
            if (field.getType() == Type.DOUBLE) {
               match = true;
            }
            break;
         case ENUM:
         case STRING:
            if (field.getType() == Type.STRING) {
               match = true;
            }
            break;
         case FLOAT:
            if (field.getType() == Type.FLOAT) {
               match = true;
            }
            break;
         case INT:
            if (field.getType() == Type.INTEGER) {
               match = true;
            }
            break;
         case LONG:
            if (field.getType() == Type.LONG) {
               match = true;
            }
            break;
         case MAP:
         case RECORD:
            if (field.getType() == Type.MAP || field.getType() == Type.LIST_MAP) {
               match = true;
            }
            break;
         case NULL:
            if (null == value) {
               match = true;
            }
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected schema type {}", new Object[]{schema.getName()}));
      }

      return match;
   }

   Map getDefaultValuesFromSchema(Schema var1, Set var2) throws IOException;

   static boolean isPrimitive(Schema.Type type) {
      return type != org.apache.avro.Schema.Type.ARRAY && type != org.apache.avro.Schema.Type.UNION && type != org.apache.avro.Schema.Type.RECORD && type != org.apache.avro.Schema.Type.MAP;
   }

   static BigDecimal bigDecimalFromBytes(byte[] decimalBytes, int scale) {
      BigInteger bigInt = new BigInteger(decimalBytes);
      return new BigDecimal(bigInt, scale);
   }

   static byte[] getBinaryEncodedAvroRecord(GenericRecord datum) throws IOException {
      ByteArrayOutputStream baos = new ByteArrayOutputStream(1024);
      DatumWriter outputDatumWriter = new GenericDatumWriter(datum.getSchema());
      BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(baos, null);
      outputDatumWriter.write(datum, encoder);
      encoder.flush();
      baos.flush();
      baos.close();
      return baos.toByteArray();
   }

   static GenericRecord getAvroRecordFromBinaryEncoding(Schema schema, byte[] data) throws IOException {
      BinaryDecoder decoder = DecoderFactory.get().binaryDecoder(data, null);
      DatumReader reader = new GenericDatumReader(schema);
      return (GenericRecord)reader.read(null, decoder);
   }

   static byte[] serializeAvroFile(Schema schema, List records) throws IOException {
      DatumWriter writer = new GenericDatumWriter(schema);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      DataFileWriter fileWriter = new DataFileWriter(writer);

      try {
         fileWriter.create(schema, out);
         Iterator var5 = records.iterator();

         while(var5.hasNext()) {
            GenericRecord record = (GenericRecord)var5.next();
            fileWriter.append(record);
         }
      } catch (Throwable var8) {
         try {
            fileWriter.close();
         } catch (Throwable var7) {
            var8.addSuppressed(var7);
         }

         throw var8;
      }

      fileWriter.close();
      return out.toByteArray();
   }
}
