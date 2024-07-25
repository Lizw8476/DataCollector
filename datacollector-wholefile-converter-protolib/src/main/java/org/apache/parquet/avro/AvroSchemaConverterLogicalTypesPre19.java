package org.apache.parquet.avro;

import com.google.common.collect.ImmutableMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.Schema.Type;
import org.apache.hadoop.conf.Configuration;
import org.apache.parquet.schema.ConversionPatterns;
import org.apache.parquet.schema.DecimalMetadata;
import org.apache.parquet.schema.GroupType;
import org.apache.parquet.schema.MessageType;
import org.apache.parquet.schema.OriginalType;
import org.apache.parquet.schema.PrimitiveType;
import org.apache.parquet.schema.Types;
import org.apache.parquet.schema.PrimitiveType.PrimitiveTypeName;
import org.apache.parquet.schema.Type.Repetition;
import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.node.NullNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroSchemaConverterLogicalTypesPre19 {
   private static final Logger LOG = LoggerFactory.getLogger(AvroSchemaConverterLogicalTypesPre19.class);
   private static final String LOGICAL_TYPE = "logicalType";
   private static final String LOGICAL_TYPE_DECIMAL = "decimal";
   private static final String LOGICAL_PROP_SCALE = "scale";
   private static final String LOGICAL_PROP_PRECISION = "precision";
   private static final String LOGICAL_TYPE_TIME_MILLIS = "time-millis";
   private static final String LOGICAL_TYPE_TIMESTAMP_MILLIS = "timestamp-millis";
   private static final String LOGICAL_TYPE_DATE = "date";
   private static final String LOGICAL_TYPE_TIME_MICROS = "time-micros";
   private static final String LOGICAL_TYPE_TIMESTAMP_MICROS = "timestamp-micros";
   public static final String ADD_LIST_ELEMENT_RECORDS = "parquet.avro.add-list-element-records";
   private static final boolean ADD_LIST_ELEMENT_RECORDS_DEFAULT = true;
   private final boolean assumeRepeatedIsListElement;
   private final boolean writeOldListStructure;

   public AvroSchemaConverterLogicalTypesPre19() {
      this.assumeRepeatedIsListElement = true;
      this.writeOldListStructure = true;
   }

   AvroSchemaConverterLogicalTypesPre19(boolean assumeRepeatedIsListElement) {
      this.assumeRepeatedIsListElement = assumeRepeatedIsListElement;
      this.writeOldListStructure = true;
   }

   public AvroSchemaConverterLogicalTypesPre19(Configuration conf) {
      this.assumeRepeatedIsListElement = conf.getBoolean("parquet.avro.add-list-element-records", true);
      this.writeOldListStructure = conf.getBoolean("parquet.avro.write-old-list-structure", true);
   }

   public static Schema getNonNull(Schema schema) {
      if (schema.getType().equals(Type.UNION)) {
         List schemas = schema.getTypes();
         if (schemas.size() == 2) {
            if (((Schema)schemas.get(0)).getType().equals(Type.NULL)) {
               return (Schema)schemas.get(1);
            } else {
               return ((Schema)schemas.get(1)).getType().equals(Type.NULL) ? (Schema)schemas.get(0) : schema;
            }
         } else {
            return schema;
         }
      } else {
         return schema;
      }
   }

   public MessageType convert(Schema avroSchema) {
      LOG.info("Using customized AvroSchemaConverter utility to convert: " + avroSchema.toString());
      if (!avroSchema.getType().equals(Type.RECORD)) {
         throw new IllegalArgumentException("Avro schema must be a record.");
      } else {
         return new MessageType(avroSchema.getFullName(), this.convertFields(avroSchema.getFields()));
      }
   }

   private List convertFields(List fields) {
      List types = new ArrayList();
      Iterator var3 = fields.iterator();

      while(var3.hasNext()) {
         Schema.Field field = (Schema.Field)var3.next();
         if (!field.schema().getType().equals(Type.NULL)) {
            types.add(this.convertField(field));
         }
      }

      return types;
   }

   private org.apache.parquet.schema.Type convertField(String fieldName, Schema schema) {
      return this.convertField(fieldName, schema, Repetition.REQUIRED);
   }

   private org.apache.parquet.schema.Type convertField(String fieldName, Schema schema, org.apache.parquet.schema.Type.Repetition repetition) {
      Schema.Type type = schema.getType();
      Types.PrimitiveBuilder builder;
      if (type.equals(Type.BOOLEAN)) {
         builder = Types.primitive(PrimitiveTypeName.BOOLEAN, repetition);
      } else if (type.equals(Type.INT)) {
         builder = Types.primitive(PrimitiveTypeName.INT32, repetition);
      } else if (type.equals(Type.LONG)) {
         builder = Types.primitive(PrimitiveTypeName.INT64, repetition);
      } else if (type.equals(Type.FLOAT)) {
         builder = Types.primitive(PrimitiveTypeName.FLOAT, repetition);
      } else if (type.equals(Type.DOUBLE)) {
         builder = Types.primitive(PrimitiveTypeName.DOUBLE, repetition);
      } else if (type.equals(Type.BYTES)) {
         builder = Types.primitive(PrimitiveTypeName.BINARY, repetition);
      } else if (type.equals(Type.STRING)) {
         builder = (Types.PrimitiveBuilder)Types.primitive(PrimitiveTypeName.BINARY, repetition).as(OriginalType.UTF8);
      } else {
         if (type.equals(Type.RECORD)) {
            return new GroupType(repetition, fieldName, this.convertFields(schema.getFields()));
         }

         if (type.equals(Type.ENUM)) {
            builder = (Types.PrimitiveBuilder)Types.primitive(PrimitiveTypeName.BINARY, repetition).as(OriginalType.ENUM);
         } else {
            if (type.equals(Type.ARRAY)) {
               if (this.writeOldListStructure) {
                  return ConversionPatterns.listType(repetition, fieldName, this.convertField("array", schema.getElementType(), Repetition.REPEATED));
               }

               return ConversionPatterns.listOfElements(repetition, fieldName, this.convertField("element", schema.getElementType()));
            }

            if (type.equals(Type.MAP)) {
               org.apache.parquet.schema.Type valType = this.convertField("value", schema.getValueType());
               return ConversionPatterns.stringKeyMapType(repetition, fieldName, valType);
            }

            if (!type.equals(Type.FIXED)) {
               if (type.equals(Type.UNION)) {
                  return this.convertUnion(fieldName, schema, repetition);
               }

               throw new UnsupportedOperationException("Cannot convert Avro type " + type);
            }

            builder = (Types.PrimitiveBuilder)Types.primitive(PrimitiveTypeName.FIXED_LEN_BYTE_ARRAY, repetition).length(schema.getFixedSize());
         }
      }

      String logicalType = schema.getProp("logicalType");
      if (logicalType != null) {
         if ("decimal".equals(logicalType)) {
            builder = (Types.PrimitiveBuilder)((Types.PrimitiveBuilder)((Types.PrimitiveBuilder)builder.as(OriginalType.DECIMAL)).precision(schema.getJsonProp("precision").getIntValue())).scale(schema.getJsonProp("scale").getIntValue());
         } else {
            OriginalType annotation = this.convertLogicalType(logicalType);
            if (annotation != null) {
               builder.as(annotation);
            }
         }
      }

      return (org.apache.parquet.schema.Type)builder.named(fieldName);
   }

   private org.apache.parquet.schema.Type convertUnion(String fieldName, Schema schema, org.apache.parquet.schema.Type.Repetition repetition) {
      List nonNullSchemas = new ArrayList(schema.getTypes().size());
      Iterator var5 = schema.getTypes().iterator();

      while(var5.hasNext()) {
         Schema childSchema = (Schema)var5.next();
         if (childSchema.getType().equals(Type.NULL)) {
            if (Repetition.REQUIRED == repetition) {
               repetition = Repetition.OPTIONAL;
            }
         } else {
            nonNullSchemas.add(childSchema);
         }
      }

      switch (nonNullSchemas.size()) {
         case 0:
            throw new UnsupportedOperationException("Cannot convert Avro union of only nulls");
         case 1:
            return this.convertField(fieldName, (Schema)nonNullSchemas.get(0), repetition);
         default:
            List unionTypes = new ArrayList(nonNullSchemas.size());
            int index = 0;
            Iterator var7 = nonNullSchemas.iterator();

            while(var7.hasNext()) {
               Schema childSchema = (Schema)var7.next();
               unionTypes.add(this.convertField("member" + index++, childSchema, Repetition.OPTIONAL));
            }

            return new GroupType(repetition, fieldName, unionTypes);
      }
   }

   private org.apache.parquet.schema.Type convertField(Schema.Field field) {
      return this.convertField(field.name(), field.schema());
   }

   public Schema convert(MessageType parquetSchema) {
      return this.convertFields(parquetSchema.getName(), parquetSchema.getFields());
   }

   Schema convert(GroupType parquetSchema) {
      return this.convertFields(parquetSchema.getName(), parquetSchema.getFields());
   }

   private Schema convertFields(String name, List parquetFields) {
      List fields = new ArrayList();
      Iterator var4 = parquetFields.iterator();

      while(var4.hasNext()) {
         org.apache.parquet.schema.Type parquetType = (org.apache.parquet.schema.Type)var4.next();
         Schema fieldSchema = this.convertField(parquetType);
         if (parquetType.isRepetition(Repetition.REPEATED)) {
            throw new UnsupportedOperationException("REPEATED not supported outside LIST or MAP. Type: " + parquetType);
         }

         if (parquetType.isRepetition(Repetition.OPTIONAL)) {
            fields.add(new Schema.Field(parquetType.getName(), optional(fieldSchema), null, NullNode.getInstance()));
         } else {
            fields.add(new Schema.Field(parquetType.getName(), fieldSchema, null, null));
         }
      }

      Schema schema = Schema.createRecord(name, null, null, false);
      schema.setFields(fields);
      return schema;
   }

   private Schema convertField(final org.apache.parquet.schema.Type parquetType) {
      if (!parquetType.isPrimitive()) {
         GroupType parquetGroupType = parquetType.asGroupType();
         OriginalType originalType = parquetGroupType.getOriginalType();
         if (originalType != null) {
            switch (originalType) {
               case LIST:
                  if (parquetGroupType.getFieldCount() != 1) {
                     throw new UnsupportedOperationException("Invalid list type " + parquetGroupType);
                  } else {
                     org.apache.parquet.schema.Type repeatedType = parquetGroupType.getType(0);
                     if (!repeatedType.isRepetition(Repetition.REPEATED)) {
                        throw new UnsupportedOperationException("Invalid list type " + parquetGroupType);
                     } else if (this.isElementType(repeatedType, parquetGroupType.getName())) {
                        return Schema.createArray(this.convertField(repeatedType));
                     } else {
                        org.apache.parquet.schema.Type elementType = repeatedType.asGroupType().getType(0);
                        if (elementType.isRepetition(Repetition.OPTIONAL)) {
                           return Schema.createArray(optional(this.convertField(elementType)));
                        }

                        return Schema.createArray(this.convertField(elementType));
                     }
                  }
               case MAP_KEY_VALUE:
               case MAP:
                  if (parquetGroupType.getFieldCount() == 1 && !parquetGroupType.getType(0).isPrimitive()) {
                     GroupType mapKeyValType = parquetGroupType.getType(0).asGroupType();
                     if (mapKeyValType.isRepetition(Repetition.REPEATED) && mapKeyValType.getFieldCount() == 2) {
                        org.apache.parquet.schema.Type keyType = mapKeyValType.getType(0);
                        if (keyType.isPrimitive() && keyType.asPrimitiveType().getPrimitiveTypeName().equals(PrimitiveTypeName.BINARY) && keyType.getOriginalType().equals(OriginalType.UTF8)) {
                           org.apache.parquet.schema.Type valueType = mapKeyValType.getType(1);
                           if (valueType.isRepetition(Repetition.OPTIONAL)) {
                              return Schema.createMap(optional(this.convertField(valueType)));
                           }

                           return Schema.createMap(this.convertField(valueType));
                        }

                        throw new IllegalArgumentException("Map key type must be binary (UTF8): " + keyType);
                     }

                     throw new UnsupportedOperationException("Invalid map type " + parquetGroupType);
                  }

                  throw new UnsupportedOperationException("Invalid map type " + parquetGroupType);
               case ENUM:
                  return Schema.create(Type.STRING);
               case UTF8:
               default:
                  throw new UnsupportedOperationException("Cannot convert Parquet type " + parquetType);
            }
         } else {
            return this.convertFields(parquetGroupType.getName(), parquetGroupType.getFields());
         }
      } else {
         PrimitiveType asPrimitive = parquetType.asPrimitiveType();
         PrimitiveType.PrimitiveTypeName parquetPrimitiveTypeName = asPrimitive.getPrimitiveTypeName();
         final OriginalType annotation = parquetType.getOriginalType();
         Schema schema = (Schema)parquetPrimitiveTypeName.convert(new PrimitiveType.PrimitiveTypeNameConverter() {
            public Schema convertBOOLEAN(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               return Schema.create(Type.BOOLEAN);
            }

            public Schema convertINT32(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               return Schema.create(Type.INT);
            }

            public Schema convertINT64(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               return Schema.create(Type.LONG);
            }

            public Schema convertINT96(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               throw new IllegalArgumentException("INT96 not yet implemented.");
            }

            public Schema convertFLOAT(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               return Schema.create(Type.FLOAT);
            }

            public Schema convertDOUBLE(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               return Schema.create(Type.DOUBLE);
            }

            public Schema convertFIXED_LEN_BYTE_ARRAY(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               int size = parquetType.asPrimitiveType().getTypeLength();
               return Schema.createFixed(parquetType.getName(), null, null, size);
            }

            public Schema convertBINARY(PrimitiveType.PrimitiveTypeName primitiveTypeName) {
               return annotation != OriginalType.UTF8 && annotation != OriginalType.ENUM ? Schema.create(Type.BYTES) : Schema.create(Type.STRING);
            }
         });
         Map logicalType = this.convertOriginalType(annotation, asPrimitive.getDecimalMetadata());
         if (logicalType != null && (annotation != OriginalType.DECIMAL || parquetPrimitiveTypeName == PrimitiveTypeName.BINARY || parquetPrimitiveTypeName == PrimitiveTypeName.FIXED_LEN_BYTE_ARRAY)) {
            Iterator var7 = logicalType.entrySet().iterator();

            while(var7.hasNext()) {
               Map.Entry entry = (Map.Entry)var7.next();
               schema.addProp((String)entry.getKey(), (String)entry.getValue());
            }
         }

         return schema;
      }
   }

   private OriginalType convertLogicalType(String logicalType) {
      if (logicalType == null) {
         return null;
      } else if ("decimal".equals(logicalType)) {
         return OriginalType.DECIMAL;
      } else if ("date".equals(logicalType)) {
         return OriginalType.DATE;
      } else if ("time-millis".equals(logicalType)) {
         return OriginalType.TIME_MILLIS;
      } else {
         return "timestamp-millis".equals(logicalType) ? OriginalType.TIMESTAMP_MILLIS : null;
      }
   }

   private Map convertOriginalType(OriginalType annotation, DecimalMetadata meta) {
      if (annotation == null) {
         return null;
      } else {
         switch (annotation) {
            case DECIMAL:
               return ImmutableMap.of("logicalType", "decimal", "precision", Integer.toString(meta.getPrecision()), "scale", Integer.toString(meta.getScale()));
            case DATE:
               return ImmutableMap.of("logicalType", "date");
            case TIME_MILLIS:
               return ImmutableMap.of("logicalType", "time-millis");
            case TIMESTAMP_MILLIS:
               return ImmutableMap.of("logicalType", "timestamp-millis");
            default:
               return null;
         }
      }
   }

   private boolean isElementType(org.apache.parquet.schema.Type repeatedType, String parentName) {
      return repeatedType.isPrimitive() || repeatedType.asGroupType().getFieldCount() > 1 || repeatedType.asGroupType().getType(0).isRepetition(Repetition.REPEATED) || repeatedType.getName().equals("array") || repeatedType.getName().equals(parentName + "_tuple") || this.assumeRepeatedIsListElement;
   }

   private static Schema optional(Schema original) {
      return Schema.createUnion(Arrays.asList(Schema.create(Type.NULL), original));
   }
}
