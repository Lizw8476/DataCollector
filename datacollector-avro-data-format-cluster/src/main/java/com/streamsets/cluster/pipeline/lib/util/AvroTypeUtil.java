package com.streamsets.cluster.pipeline.lib.util;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Maps;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.avro.AvroErrors;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.lib.util.CommonError;
import com.streamsets.pipeline.lib.util.JsonUtil;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.avro.AvroRuntimeException;
import org.apache.avro.Schema;
import org.apache.avro.Schema.Type;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericFixed;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.util.Utf8;
import org.codehaus.jackson.JsonNode;
import org.jetbrains.annotations.NotNull;

public class AvroTypeUtil implements AvroTypeUtilInterface {
   public Field avroToSdcField(Record record, Schema schema, Object value, boolean skipAvroUnionIndexes) {
      return this.avroToSdcField(record, "", schema, value, skipAvroUnionIndexes);
   }

   public Field avroToSdcField(Record record, String fieldPath, Schema schema, Object value, boolean skipAvroUnionIndexes) {
      List unionTypes;
      Field returnField;
      int i;
      int scale;
      if (schema.getType() == Type.UNION) {
         unionTypes = schema.getTypes();
         int typeIndex;
         if (unionTypes.size() == 2 && ((Schema)unionTypes.get(0)).getType() == Type.NULL) {
            if (value == null) {
               returnField = Field.create(AvroTypeUtilInterface.getFieldType((Schema)unionTypes.get(1)), null);
               String logicalType = ((Schema)unionTypes.get(1)).getProp("logicalType");
               if (logicalType != null && logicalType.equals("decimal")) {
                  i = this.getJsonPropSafely((Schema)unionTypes.get(1), "scale").getIntValue();
                  scale = this.getJsonPropSafely((Schema)unionTypes.get(1), "precision").getIntValue();
                  returnField.setAttribute("scale", String.valueOf(i));
                  returnField.setAttribute("precision", String.valueOf(scale));
               }

               return returnField;
            }

            typeIndex = 1;
            schema = (Schema)unionTypes.get(1);
         } else {
            typeIndex = GenericData.get().resolveUnion(schema, value);
            schema = (Schema)unionTypes.get(typeIndex);
         }

         if (!skipAvroUnionIndexes) {
            record.getHeader().setAttribute("avro.union.typeIndex." + fieldPath, String.valueOf(typeIndex));
         }
      }

      if (value == null) {
         return Field.create(AvroTypeUtilInterface.getFieldType(schema), null);
      } else {
         unionTypes = null;
         String logicalType = schema.getProp("logicalType");
         if (logicalType != null && !logicalType.isEmpty()) {
            returnField = null;
            switch (logicalType) {
               case "decimal":
                  if (schema.getType() != Type.BYTES) {
                     throw new IllegalStateException("Unexpected physical type for logical decimal type: " + schema.getType());
                  }

                  scale = this.getJsonPropSafely(schema, "scale").getIntValue();
                  int precision = this.getJsonPropSafely(schema, "precision").getIntValue();
                  if (value instanceof ByteBuffer) {
                     byte[] decimalBytes = ((ByteBuffer)value).array();
                     value = AvroTypeUtilInterface.bigDecimalFromBytes(decimalBytes, scale);
                  }

                  returnField = Field.create(com.streamsets.pipeline.api.Field.Type.DECIMAL, value);
                  returnField.setAttribute("scale", String.valueOf(scale));
                  returnField.setAttribute("precision", String.valueOf(precision));
                  break;
               case "date":
                  if (schema.getType() != Type.INT) {
                     throw new IllegalStateException("Unexpected physical type for logical date type: " + schema.getType());
                  }

                  if (value instanceof Integer) {
                     long millis = AvroTypeUtilInterface.daysToMillis((Integer)value);
                     value = new Date(millis);
                  }

                  returnField = Field.create(com.streamsets.pipeline.api.Field.Type.DATE, value);
                  break;
               case "time-millis":
                  if (schema.getType() != Type.INT) {
                     throw new IllegalStateException("Unexpected physical type for logical time millis type: " + schema.getType());
                  }

                  returnField = Field.create(com.streamsets.pipeline.api.Field.Type.TIME, (long)(Integer)value);
                  break;
               case "time-micros":
                  if (schema.getType() != Type.LONG) {
                     throw new IllegalStateException("Unexpected physical type for logical time micros type: " + schema.getType());
                  }

                  returnField = Field.create(com.streamsets.pipeline.api.Field.Type.LONG, value);
                  break;
               case "timestamp-millis":
                  if (schema.getType() != Type.LONG) {
                     throw new IllegalStateException("Unexpected physical type for logical timestamp millis type: " + schema.getType());
                  }

                  returnField = Field.create(com.streamsets.pipeline.api.Field.Type.DATETIME, value);
                  break;
               case "timestamp-micros":
                  if (schema.getType() != Type.LONG) {
                     throw new IllegalStateException("Unexpected physical type for logical timestamp micros type: " + schema.getType());
                  }

                  returnField = Field.create(com.streamsets.pipeline.api.Field.Type.LONG, value);
            }

            if (returnField != null) {
               returnField.setAttribute("avro.type", logicalType);
               return returnField;
            }
         }

         Field f;
         switch (schema.getType()) {
            case ARRAY:
               List objectList = (List)value;
               List list = new ArrayList(objectList.size());

               for(i = 0; i < objectList.size(); ++i) {
                  list.add(this.avroToSdcField(record, fieldPath + "[" + i + "]", schema.getElementType(), objectList.get(i), skipAvroUnionIndexes));
               }

               f = Field.create(list);
               break;
            case BOOLEAN:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.BOOLEAN, value);
               break;
            case BYTES:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.BYTE_ARRAY, ((ByteBuffer)value).array());
               break;
            case DOUBLE:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.DOUBLE, value);
               break;
            case ENUM:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.STRING, value);
               break;
            case FIXED:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.BYTE_ARRAY, ((GenericFixed)value).bytes());
               break;
            case FLOAT:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.FLOAT, value);
               break;
            case INT:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.INTEGER, value);
               break;
            case LONG:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.LONG, value);
               break;
            case MAP:
               Map avroMap = (Map)value;
               Map map = new LinkedHashMap();

               Map.Entry entry;
               String key;
               for(Iterator var24 = avroMap.entrySet().iterator(); var24.hasNext(); map.put(key, this.avroToSdcField(record, fieldPath + "/" + key, schema.getValueType(), entry.getValue(), skipAvroUnionIndexes))) {
                  entry = (Map.Entry)var24.next();
                  if (entry.getKey() instanceof Utf8) {
                     key = entry.getKey().toString();
                  } else {
                     if (!(entry.getKey() instanceof String)) {
                        throw new IllegalStateException(Utils.format("Unrecognized type for avro value: {}", new Object[]{entry.getKey().getClass().getName()}));
                     }

                     key = (String)entry.getKey();
                  }
               }

               f = Field.create(map);
               break;
            case NULL:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.MAP, null);
               break;
            case RECORD:
               GenericRecord avroRecord = (GenericRecord)value;
               LinkedHashMap recordMap = new LinkedHashMap();
               Iterator var14 = schema.getFields().iterator();

               while(var14.hasNext()) {
                  Schema.Field field = (Schema.Field)var14.next();
                  Field temp = this.avroToSdcField(record, fieldPath + "/" + field.name(), field.schema(), avroRecord.get(field.name()), skipAvroUnionIndexes);
                  if (temp != null) {
                     recordMap.put(field.name(), temp);
                  }
               }

               f = Field.createListMap(recordMap);
               break;
            case STRING:
               f = Field.create(com.streamsets.pipeline.api.Field.Type.STRING, value.toString());
               break;
            default:
               throw new IllegalStateException("Unexpected schema type " + schema.getType());
         }

         return f;
      }
   }

   public Object sdcRecordToAvro(Record record, Schema schema, Map defaultValueMap) throws StageException, IOException {
      return this.sdcRecordToAvro(record, record.get(), schema, defaultValueMap);
   }

   @VisibleForTesting
   public Object sdcRecordToAvro(Record record, Field field, Schema schema, Map defaultValueMap) throws StageException {
      if (field != null && field.getValue() != null) {
         if (schema.getType() == Type.UNION) {
            List unionTypes = schema.getTypes();
            if (unionTypes.size() == 2 && ((Schema)unionTypes.get(0)).getType() == Type.NULL) {
               schema = (Schema)unionTypes.get(1);
            } else {
               Object object = JsonUtil.fieldToJsonObject(record, field);
               if (field.getType() == com.streamsets.pipeline.api.Field.Type.DECIMAL || field.getType() == com.streamsets.pipeline.api.Field.Type.BYTE_ARRAY) {
                  object = ByteBuffer.wrap(new byte[0]);
               }

               if (field.getType() == com.streamsets.pipeline.api.Field.Type.DATE) {
                  object = 0;
               }

               try {
                  int typeIndex = GenericData.get().resolveUnion(schema, object);
                  schema = (Schema)schema.getTypes().get(typeIndex);
               } catch (AvroRuntimeException var22) {
                  Schema match = AvroTypeUtilInterface.bestEffortResolve(schema, field, object);
                  if (match == null) {
                     String objectType = object == null ? "null" : object.getClass().getName();
                     throw new StageException(CommonError.CMN_0106, new Object[]{field.getType().name(), objectType, schema.toString(), var22.toString(), var22});
                  }

                  schema = match;
               }
            }
         }

         String logicalType = schema.getProp("logicalType");
         int i;
         if (logicalType != null && !logicalType.isEmpty()) {
            try {
               switch (logicalType) {
                  case "decimal":
                     if (schema.getType() != Type.BYTES) {
                        throw new IllegalStateException("Unexpected physical type for logical decimal type: " + schema.getType());
                     }

                     i = this.getJsonPropSafely(schema, "scale").getIntValue();
                     return ByteBuffer.wrap(field.getValueAsDecimal().setScale(i).unscaledValue().toByteArray());
                  case "date":
                     if (schema.getType() != Type.INT) {
                        throw new IllegalStateException("Unexpected physical type for logical date type: " + schema.getType());
                     }

                     return AvroTypeUtilInterface.millisToDays(field.getValueAsDate().getTime());
                  case "time-millis":
                     if (schema.getType() != Type.INT) {
                        throw new IllegalStateException("Unexpected physical type for logical time millis type: " + schema.getType());
                     }

                     return (int)field.getValueAsTime().getTime();
                  case "time-micros":
                     if (schema.getType() != Type.LONG) {
                        throw new IllegalStateException("Unexpected physical type for logical time micros type: " + schema.getType());
                     }

                     return field.getValueAsLong();
                  case "timestamp-millis":
                     if (schema.getType() != Type.LONG) {
                        throw new IllegalStateException("Unexpected physical type for logical timestamp millis type: " + schema.getType());
                     }

                     return field.getValueAsDatetime().getTime();
                  case "timestamp-micros":
                     if (schema.getType() != Type.LONG) {
                        throw new IllegalStateException("Unexpected physical type for logical timestamp micros type: " + schema.getType());
                     }

                     return field.getValueAsLong();
               }
            } catch (IllegalArgumentException var19) {
               throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_05, new Object[]{"logical type: " + logicalType, field.getType()});
            } catch (ArithmeticException var20) {
               throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_06, new Object[]{field.getValue() != null ? field.getValue().toString() : "null", field.getType(), schema.toString(), var20.toString(), var20});
            }
         }

         try {
            Object obj;
            switch (schema.getType()) {
               case ARRAY:
                  List valueAsList = field.getValueAsList();
                  List toReturn = new ArrayList(valueAsList.size());

                  for(i = 0; i < valueAsList.size(); ++i) {
                     toReturn.add(this.sdcRecordToAvro(record, (Field)valueAsList.get(i), schema.getElementType(), defaultValueMap));
                  }

                  obj = toReturn;
                  break;
               case BOOLEAN:
                  obj = field.getValueAsBoolean();
                  break;
               case BYTES:
                  obj = ByteBuffer.wrap(field.getValueAsByteArray());
                  break;
               case DOUBLE:
                  obj = field.getValueAsDouble();
                  break;
               case ENUM:
                  obj = new GenericData.EnumSymbol(schema, field.getValueAsString());
                  break;
               case FIXED:
                  obj = new GenericData.Fixed(schema, field.getValueAsByteArray());
                  break;
               case FLOAT:
                  obj = field.getValueAsFloat();
                  break;
               case INT:
                  obj = field.getValueAsInteger();
                  break;
               case LONG:
                  obj = field.getValueAsLong();
                  break;
               case MAP:
                  Map map = field.getValueAsMap();
                  Map toReturnMap = new LinkedHashMap();
                  if (map != null) {
                     Iterator var30 = map.entrySet().iterator();

                     while(var30.hasNext()) {
                        Map.Entry e = (Map.Entry)var30.next();
                        if (map.containsKey(e.getKey())) {
                           toReturnMap.put((String)e.getKey(), this.sdcRecordToAvro(record, (Field)e.getValue(), schema.getValueType(), defaultValueMap));
                        }
                     }
                  }

                  obj = toReturnMap;
                  break;
               case NULL:
               default:
                  obj = null;
                  break;
               case RECORD:
                  Map valueAsMap = field.getValueAsMap();
                  GenericRecord genericRecord = new GenericData.Record(schema);
                  Iterator var13 = schema.getFields().iterator();

                  while(true) {
                     while(var13.hasNext()) {
                        Schema.Field f = (Schema.Field)var13.next();
                        Field containedField = AvroTypeUtilInterface.getFieldIfContained(valueAsMap, f.name());
                        Object v;
                        if (containedField != null) {
                           Schema fieldSchema = f.schema();
                           Iterator var33 = f.getJsonProps().entrySet().iterator();

                           while(var33.hasNext()) {
                              Map.Entry entry = (Map.Entry)var33.next();
                              fieldSchema.addProp((String)entry.getKey(), (JsonNode)entry.getValue());
                           }

                           v = this.sdcRecordToAvro(record, containedField, fieldSchema, defaultValueMap);
                           if (v == null) {
                              String key = schema.getFullName() + "." + f.name();
                              if (!defaultValueMap.containsKey(key)) {
                                 if (fieldSchema.getType() != Type.UNION && fieldSchema.getType() != Type.NULL) {
                                    throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_01, new Object[]{record.getHeader().getSourceId(), key});
                                 }
                              } else {
                                 v = defaultValueMap.get(key);
                              }
                           }

                           genericRecord.put(f.name(), v);
                        } else {
                           String key = schema.getFullName() + "." + f.name();
                           if (!defaultValueMap.containsKey(key)) {
                              throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_00, new Object[]{record.getHeader().getSourceId(), key});
                           }

                           v = defaultValueMap.get(key);
                           genericRecord.put(f.name(), v);
                        }
                     }

                     obj = genericRecord;
                     return obj;
                  }
               case STRING:
                  obj = field.getValueAsString();
            }

            return obj;
         } catch (IllegalArgumentException var21) {
            throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_05, new Object[]{schema.getType(), field.getType()});
         }
      } else {
         return null;
      }
   }

   public @NotNull JsonNode getJsonPropSafely(Schema schema, String property) {
      JsonNode node = schema.getJsonProp(property);
      return node;
   }

   public Map getDefaultValuesFromSchema(Schema schema, Set processedSchemaSet) throws IOException {
      if (!processedSchemaSet.contains(schema.getFullName()) && !AvroTypeUtilInterface.isPrimitive(schema.getType())) {
         if (schema.getType() != Type.ARRAY) {
            processedSchemaSet.add(schema.getFullName());
         }

         HashMap defValMap;
         Iterator var4;
         defValMap = new HashMap();
         label78:
         switch (schema.getType()) {
            case ARRAY:
               defValMap.putAll(this.getDefaultValuesFromSchema(schema.getElementType(), processedSchemaSet));
               break;
            case MAP:
               defValMap.putAll(this.getDefaultValuesFromSchema(schema.getValueType(), processedSchemaSet));
               break;
            case RECORD:
               var4 = schema.getFields().iterator();

               while(true) {
                  while(true) {
                     Schema.Field f;
                     do {
                        if (!var4.hasNext()) {
                           break label78;
                        }

                        f = (Schema.Field)var4.next();
                        JsonNode jsonNode = f.defaultValue();
                        if (jsonNode != null) {
                           try {
                              Object v = getDefaultValue(jsonNode, f.schema());
                              defValMap.put(schema.getFullName() + "." + f.name(), v);
                           } catch (IOException var10) {
                              throw new IOException(Utils.format(AvroErrors.AVRO_GENERATOR_01.getMessage(), new Object[]{schema.getFullName() + "." + f.name(), var10.toString()}), var10);
                           }
                        }
                     } while(AvroTypeUtilInterface.isPrimitive(f.schema().getType()));

                     switch (f.schema().getType()) {
                        case ARRAY:
                           defValMap.putAll(this.getDefaultValuesFromSchema(f.schema().getElementType(), processedSchemaSet));
                           break;
                        case MAP:
                           defValMap.putAll(this.getDefaultValuesFromSchema(f.schema().getValueType(), processedSchemaSet));
                           break;
                        case RECORD:
                           defValMap.putAll(this.getDefaultValuesFromSchema(f.schema(), processedSchemaSet));
                           break;
                        case UNION:
                           Iterator var8 = f.schema().getTypes().iterator();

                           while(var8.hasNext()) {
                              Schema s = (Schema)var8.next();
                              defValMap.putAll(this.getDefaultValuesFromSchema(s, processedSchemaSet));
                           }
                     }
                  }
               }
            case UNION:
               var4 = schema.getTypes().iterator();

               while(var4.hasNext()) {
                  Schema s = (Schema)var4.next();
                  defValMap.putAll(this.getDefaultValuesFromSchema(s, processedSchemaSet));
               }
         }

         if (LOG.isTraceEnabled()) {
            LOG.trace("Default map for schema: {}", schema);
            var4 = defValMap.entrySet().iterator();

            while(var4.hasNext()) {
               Map.Entry entry = (Map.Entry)var4.next();
               LOG.trace("  Entry {} = {}", entry.getKey(), entry.getValue());
            }
         }

         return defValMap;
      } else {
         return Maps.newHashMap();
      }
   }

   private static Object getDefaultValue(JsonNode jsonNode, Schema schema) throws IOException {
      switch (schema.getType()) {
         case ARRAY:
            List values = new ArrayList();
            Iterator elements = jsonNode.getElements();

            while(elements.hasNext()) {
               values.add(getDefaultValue((JsonNode)elements.next(), schema.getElementType()));
            }

            return values;
         case BOOLEAN:
            return jsonNode.getBooleanValue();
         case BYTES:
         case FIXED:
            return jsonNode.getBinaryValue();
         case DOUBLE:
         case FLOAT:
            return jsonNode.getDoubleValue();
         case ENUM:
         case STRING:
            return jsonNode.getTextValue();
         case INT:
            return jsonNode.getIntValue();
         case LONG:
            return jsonNode.getLongValue();
         case MAP:
            Map map = new HashMap();
            Iterator fields = jsonNode.getFields();

            while(fields.hasNext()) {
               Map.Entry next = (Map.Entry)fields.next();
               map.put((String)next.getKey(), getDefaultValue((JsonNode)next.getValue(), schema.getValueType()));
            }

            return map;
         case NULL:
            if (!jsonNode.isNull()) {
               throw new IOException(Utils.format(AvroErrors.AVRO_GENERATOR_02.getMessage(), new Object[]{jsonNode.toString()}));
            }

            return null;
         case RECORD:
            LinkedHashMap recordMap = new LinkedHashMap();
            Iterator recordFields = jsonNode.getFields();

            while(recordFields.hasNext()) {
               Map.Entry next = (Map.Entry)recordFields.next();
               recordMap.put((String)next.getKey(), getDefaultValue((JsonNode)next.getValue(), schema.getValueType()));
            }

            return recordMap;
         case UNION:
            Schema unionSchema = (Schema)schema.getTypes().get(0);
            return getDefaultValue(jsonNode, unionSchema);
         default:
            throw new IllegalStateException(Utils.format("Unexpected schema type {}", new Object[]{schema.getType().getName()}));
      }
   }
}
