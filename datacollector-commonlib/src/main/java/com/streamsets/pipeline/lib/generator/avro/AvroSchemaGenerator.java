package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.commons.lang.StringUtils;

public class AvroSchemaGenerator {
   private AvroSchemaGenerator() {
   }

   public static Map initDefaultValues(List avroDefaultConfig) {
      Map defaultValuesForTypes = new EnumMap(Schema.Type.class);
      Iterator var2 = avroDefaultConfig.iterator();

      while(var2.hasNext()) {
         AvroDefaultConfig defaultConfig = (AvroDefaultConfig)var2.next();
         if (defaultValuesForTypes.containsKey(defaultConfig.avroType.getType())) {
            throw new StageException(Errors.SCHEMA_GEN_0009, new Object[]{defaultConfig.avroType.getLabel()});
         }

         defaultValuesForTypes.put(defaultConfig.avroType.getType(), convertToObject(defaultConfig));
      }

      return defaultValuesForTypes;
   }

   public static Object convertToObject(AvroDefaultConfig defaultConfig) {
      switch (defaultConfig.avroType) {
         case BOOLEAN:
            return Boolean.parseBoolean(defaultConfig.defaultValue);
         case INTEGER:
            return Integer.parseInt(defaultConfig.defaultValue);
         case LONG:
            return Long.parseLong(defaultConfig.defaultValue);
         case FLOAT:
            return Float.parseFloat(defaultConfig.defaultValue);
         case DOUBLE:
            return Double.parseDouble(defaultConfig.defaultValue);
         case STRING:
            return defaultConfig.defaultValue;
         default:
            throw new IllegalArgumentException("Unknown type: " + defaultConfig.avroType);
      }
   }

   public static String generate(Record record, AvroSchemaGeneratorConfig config) throws OnRecordErrorException {
      Field rootField = record.get();
      if (!rootField.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
         throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0003, new Object[]{rootField.getType().name()});
      } else {
         List recordFields = new ArrayList();
         Iterator var4 = record.get().getValueAsMap().entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            recordFields.add(schemaFieldForType("/" + (String)entry.getKey(), record, (String)entry.getKey(), (Field)entry.getValue(), config));
         }

         Schema recordSchema = Schema.createRecord(config.getSchemaName(), config.getAvroDoc(), config.getAvroNamespace(), false);
         recordSchema.setFields(recordFields);
         return recordSchema.toString();
      }
   }

   private static Schema.Field schemaFieldForType(String fieldPath, Record record, String fieldName, Field field, AvroSchemaGeneratorConfig config) throws OnRecordErrorException {
      Schema simpleSchema = simpleSchemaForType(fieldPath, record, field, config);
      Schema finalSchema = simpleSchema;
      if (config.isNullableFields()) {
         finalSchema = Schema.createUnion(new Schema[]{Schema.create(org.apache.avro.Schema.Type.NULL), simpleSchema});
      }

      return new Schema.Field(fieldName, finalSchema, null, getDefaultValue(simpleSchema, config));
   }

   private static Schema complexSchemaForType(String fieldPath, Record record, Field field, AvroSchemaGeneratorConfig config) throws OnRecordErrorException {
      Schema simpleSchema = simpleSchemaForType(fieldPath, record, field, config);
      Schema finalSchema = simpleSchema;
      if (config.isNullableFields()) {
         finalSchema = Schema.createUnion(new Schema[]{Schema.create(org.apache.avro.Schema.Type.NULL), simpleSchema});
      }

      Object defaultValue = getDefaultValue(simpleSchema, config);
      if (defaultValue != null) {
         finalSchema.addProp("defaultValue", defaultValue);
      }

      return finalSchema;
   }

   private static Schema simpleSchemaForType(String fieldPath, Record record, Field field, AvroSchemaGeneratorConfig config) throws OnRecordErrorException {
      switch (field.getType()) {
         case BOOLEAN:
            return Schema.create(org.apache.avro.Schema.Type.BOOLEAN);
         case INTEGER:
            return Schema.create(org.apache.avro.Schema.Type.INT);
         case LONG:
            return Schema.create(org.apache.avro.Schema.Type.LONG);
         case FLOAT:
            return Schema.create(org.apache.avro.Schema.Type.FLOAT);
         case DOUBLE:
            return Schema.create(org.apache.avro.Schema.Type.DOUBLE);
         case STRING:
            return Schema.create(org.apache.avro.Schema.Type.STRING);
         case BYTE_ARRAY:
            return Schema.create(org.apache.avro.Schema.Type.BYTES);
         case DECIMAL:
            int precision = getDecimalScaleOrPrecision(record, field, config.getPrecisionAttribute(), config.getDefaultPrecision(), 1);
            int scale = getDecimalScaleOrPrecision(record, field, config.getScaleAttribute(), config.getDefaultScale(), 0);
            Schema decimalSchema = Schema.create(org.apache.avro.Schema.Type.BYTES);
            decimalSchema.addProp("logicalType", "decimal");
            decimalSchema.addProp("precision", precision);
            decimalSchema.addProp("scale", scale);
            return decimalSchema;
         case DATE:
            Schema dateSchema = Schema.create(org.apache.avro.Schema.Type.INT);
            dateSchema.addProp("logicalType", "date");
            return dateSchema;
         case TIME:
            Schema timeSchema = Schema.create(org.apache.avro.Schema.Type.INT);
            timeSchema.addProp("logicalType", "time-millis");
            return timeSchema;
         case DATETIME:
            Schema dateTimeSchema = Schema.create(org.apache.avro.Schema.Type.LONG);
            dateTimeSchema.addProp("logicalType", "timestamp-millis");
            return dateTimeSchema;
         case LIST:
            if (field.getValueAsList().isEmpty()) {
               throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0006, new Object[]{fieldPath});
            } else {
               Schema itemSchema = null;
               int index = 0;

               for(Iterator var16 = field.getValueAsList().iterator(); var16.hasNext(); ++index) {
                  Field listItem = (Field)var16.next();
                  Schema currentListItemSchema = complexSchemaForType(fieldPath + "[" + index + "]", record, listItem, config);
                  if (itemSchema == null) {
                     itemSchema = currentListItemSchema;
                  } else if (!itemSchema.equals(currentListItemSchema)) {
                     throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0005, new Object[]{fieldPath, itemSchema, currentListItemSchema});
                  }
               }

               return Schema.createArray(itemSchema);
            }
         case MAP:
         case LIST_MAP:
            if (field.getValueAsMap() != null && !field.getValueAsMap().isEmpty()) {
               Schema mapSchema = null;
               Iterator var13 = field.getValueAsMap().entrySet().iterator();

               while(var13.hasNext()) {
                  Map.Entry item = (Map.Entry)var13.next();
                  Schema currentListItemSchema = complexSchemaForType(fieldPath + "/" + (String)item.getKey(), record, (Field)item.getValue(), config);
                  if (mapSchema == null) {
                     mapSchema = currentListItemSchema;
                  } else if (!mapSchema.equals(currentListItemSchema)) {
                     throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0007, new Object[]{fieldPath, mapSchema, currentListItemSchema});
                  }
               }

               return Schema.createMap(mapSchema);
            }

            throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0008, new Object[]{fieldPath});
         case SHORT:
            if (config.isExpandTypes()) {
               return Schema.create(org.apache.avro.Schema.Type.INT);
            }
         case CHAR:
            if (config.isExpandTypes()) {
               return Schema.create(org.apache.avro.Schema.Type.STRING);
            }
         case BYTE:
         case FILE_REF:
         default:
            throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0002, new Object[]{field.getType()});
      }
   }

   private static int getDecimalScaleOrPrecision(Record record, Field field, String attributeName, int defaultValue, int minAllowed) throws OnRecordErrorException {
      int finalValue = -1;
      String stringValue = field.getAttribute(attributeName);
      if (!StringUtils.isEmpty(stringValue)) {
         finalValue = Integer.valueOf(stringValue);
      }

      if (finalValue < minAllowed) {
         finalValue = defaultValue;
      }

      if (finalValue < minAllowed) {
         throw new OnRecordErrorException(record, Errors.SCHEMA_GEN_0004, new Object[]{finalValue, field});
      } else {
         return finalValue;
      }
   }

   private static Object getDefaultValue(Schema schema, AvroSchemaGeneratorConfig config) {
      if (config.isNullableFields() && config.isDefaultNullable()) {
         return org.apache.avro.Schema.Field.NULL_DEFAULT_VALUE;
      } else {
         return !config.isNullableFields() && config.getDefaultValuesForTypes().containsKey(schema.getType()) ? config.getDefaultValuesForTypes().get(schema.getType()) : null;
      }
   }
}
