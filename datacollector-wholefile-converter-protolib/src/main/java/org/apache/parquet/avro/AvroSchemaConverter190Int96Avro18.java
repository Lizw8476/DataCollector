package org.apache.parquet.avro;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import org.apache.avro.JsonProperties;
import org.apache.avro.LogicalType;
import org.apache.avro.LogicalTypes;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroSchemaConverter190Int96Avro18 {
   private static final Logger LOG = LoggerFactory.getLogger(AvroSchemaConverter190Int96Avro18.class);
   public static final String ADD_LIST_ELEMENT_RECORDS = "parquet.avro.add-list-element-records";
   private static final boolean ADD_LIST_ELEMENT_RECORDS_DEFAULT = true;
   private final boolean assumeRepeatedIsListElement;
   private final boolean writeOldListStructure;

   public AvroSchemaConverter190Int96Avro18(Configuration conf) {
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
      if (!avroSchema.getType().equals(Type.RECORD)) {
         throw new IllegalArgumentException("Avro schema must be a record.");
      } else {
         LOG.debug("Converting avro schema to parquet");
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
      LOG.debug("Converting field: {}", fieldName);
      return this.convertFieldUsingLogicalType(fieldName, schema, repetition);
   }

   private org.apache.parquet.schema.Type convertFieldUsingLogicalType(String fieldName, Schema schema, org.apache.parquet.schema.Type.Repetition repetition) {
      LOG.debug("Converting field: {} using LogicalType", fieldName);
      Schema.Type type = schema.getType();
      LogicalType logicalType = schema.getLogicalType();
      Types.PrimitiveBuilder builder;
      if (type.equals(Type.BOOLEAN)) {
         builder = Types.primitive(PrimitiveTypeName.BOOLEAN, repetition);
      } else if (type.equals(Type.INT)) {
         builder = Types.primitive(PrimitiveTypeName.INT32, repetition);
      } else if (type.equals(Type.LONG)) {
         if (!(logicalType instanceof LogicalTypes.TimestampMillis) && !(logicalType instanceof LogicalTypes.TimestampMicros)) {
            builder = Types.primitive(PrimitiveTypeName.INT64, repetition);
         } else {
            LOG.debug("Logical type is a timestamp millis or micros");
            builder = Types.primitive(PrimitiveTypeName.INT96, repetition);
         }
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

      if (logicalType != null && !(logicalType instanceof LogicalTypes.TimestampMillis) && !(logicalType instanceof LogicalTypes.TimestampMicros)) {
         if (logicalType instanceof LogicalTypes.Decimal) {
            builder = (Types.PrimitiveBuilder)((Types.PrimitiveBuilder)((Types.PrimitiveBuilder)builder.as(OriginalType.DECIMAL)).precision(((LogicalTypes.Decimal)logicalType).getPrecision())).scale(((LogicalTypes.Decimal)logicalType).getScale());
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
            fields.add(new Schema.Field(parquetType.getName(), optional(fieldSchema), null, JsonProperties.NULL_VALUE));
         } else {
            fields.add(new Schema.Field(parquetType.getName(), fieldSchema, null, null));
         }
      }

      Schema schema = Schema.createRecord(name, null, null, false);
      schema.setFields(fields);
      return schema;
   }

   private Schema convertField(final org.apache.parquet.schema.Type parquetType) {
      if (parquetType.isPrimitive()) {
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
               AvroSchemaConverter190Int96Avro18.LOG.debug("INT96 being converted to long though losing precision if value uses more than 64 bits");
               return Schema.create(Type.LONG);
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
         schema = this.addLogicalTypeToSchema(schema, annotation, asPrimitive, parquetPrimitiveTypeName);
         return schema;
      } else {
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
      }
   }

   private Schema addLogicalTypeToSchema(Schema schema, OriginalType annotation, PrimitiveType asPrimitive, PrimitiveType.PrimitiveTypeName parquetPrimitiveTypeName) {
      LogicalType logicalType = this.convertOriginalTypeToLogicalType(annotation, asPrimitive.getDecimalMetadata());
      if (logicalType != null && (annotation != OriginalType.DECIMAL || parquetPrimitiveTypeName == PrimitiveTypeName.BINARY || parquetPrimitiveTypeName == PrimitiveTypeName.FIXED_LEN_BYTE_ARRAY)) {
         schema = logicalType.addToSchema(schema);
      }

      return schema;
   }

   private OriginalType convertLogicalType(LogicalType logicalType) {
      if (logicalType == null) {
         return null;
      } else if (logicalType instanceof LogicalTypes.Decimal) {
         return OriginalType.DECIMAL;
      } else if (logicalType instanceof LogicalTypes.Date) {
         return OriginalType.DATE;
      } else if (logicalType instanceof LogicalTypes.TimeMillis) {
         return OriginalType.TIME_MILLIS;
      } else if (logicalType instanceof LogicalTypes.TimeMicros) {
         return OriginalType.TIME_MICROS;
      } else if (logicalType instanceof LogicalTypes.TimestampMillis) {
         return OriginalType.TIMESTAMP_MILLIS;
      } else {
         return logicalType instanceof LogicalTypes.TimestampMicros ? OriginalType.TIMESTAMP_MICROS : null;
      }
   }

   private LogicalType convertOriginalTypeToLogicalType(OriginalType annotation, DecimalMetadata meta) {
      if (annotation == null) {
         return null;
      } else {
         switch (annotation) {
            case DECIMAL:
               return LogicalTypes.decimal(meta.getPrecision(), meta.getScale());
            case DATE:
               return LogicalTypes.date();
            case TIME_MILLIS:
               return LogicalTypes.timeMillis();
            case TIME_MICROS:
               return LogicalTypes.timeMicros();
            case TIMESTAMP_MILLIS:
               return LogicalTypes.timestampMillis();
            case TIMESTAMP_MICROS:
               return LogicalTypes.timestampMicros();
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
