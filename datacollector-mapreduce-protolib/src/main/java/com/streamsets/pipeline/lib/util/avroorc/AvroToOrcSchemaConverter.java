package com.streamsets.pipeline.lib.util.avroorc;

import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.avro.Schema;
import org.apache.avro.Schema.Type;
import org.apache.orc.TypeDescription;
import org.codehaus.jackson.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AvroToOrcSchemaConverter {
   private static final Logger LOG = LoggerFactory.getLogger(AvroToOrcSchemaConverter.class);

   public static TypeDescription getOrcSchema(Schema avroSchema) {
      String logicalType = avroSchema.getProp("logicalType");
      if (logicalType != null) {
         switch (logicalType) {
            case "decimal":
               int precision = avroSchema.getJsonProp("precision").getIntValue();
               TypeDescription decimalType = TypeDescription.createDecimal().withPrecision(precision);
               JsonNode scaleAttr = avroSchema.getJsonProp("scale");
               if (scaleAttr != null) {
                  int scale = scaleAttr.getIntValue();
                  decimalType = decimalType.withScale(scale);
               } else {
                  decimalType = decimalType.withScale(0);
               }

               return decimalType;
            case "date":
               return TypeDescription.createDate();
            case "time-millis":
               return TypeDescription.createInt();
            case "time-micros":
               return TypeDescription.createLong();
            case "timestamp-millis":
               return TypeDescription.createTimestamp();
            case "timestamp-micros":
               return TypeDescription.createTimestamp();
         }
      }

      Schema.Type type = avroSchema.getType();
      switch (type) {
         case NULL:
            TypeDescription nullUnion = TypeDescription.createUnion();
            return nullUnion;
         case LONG:
            return TypeDescription.createLong();
         case INT:
            return TypeDescription.createInt();
         case BYTES:
            return TypeDescription.createBinary();
         case ARRAY:
            return TypeDescription.createList(getOrcSchema(avroSchema.getElementType()));
         case RECORD:
            TypeDescription recordStruct = TypeDescription.createStruct();
            Iterator var13 = avroSchema.getFields().iterator();

            while(var13.hasNext()) {
               Schema.Field field2 = (Schema.Field)var13.next();
               Schema fieldSchema = field2.schema();
               TypeDescription fieldType = getOrcSchema(fieldSchema);
               if (fieldType != null) {
                  recordStruct.addField(field2.name(), fieldType);
               }
            }

            return recordStruct;
         case MAP:
            return TypeDescription.createMap(TypeDescription.createString(), getOrcSchema(avroSchema.getValueType()));
         case UNION:
            List nonNullMembers = (List)avroSchema.getTypes().stream().filter((schema) -> {
               return !Type.NULL.equals(schema.getType());
            }).collect(Collectors.toList());
            if (nonNullMembers.isEmpty()) {
               return TypeDescription.createUnion();
            } else {
               if (nonNullMembers.size() == 1) {
                  return getOrcSchema((Schema)nonNullMembers.get(0));
               }

               TypeDescription union = TypeDescription.createUnion();
               Iterator var15 = nonNullMembers.iterator();

               while(var15.hasNext()) {
                  Schema childSchema = (Schema)var15.next();
                  union.addUnionChild(getOrcSchema(childSchema));
               }

               return union;
            }
         case STRING:
            return TypeDescription.createString();
         case FLOAT:
            return TypeDescription.createFloat();
         case DOUBLE:
            return TypeDescription.createDouble();
         case BOOLEAN:
            return TypeDescription.createBoolean();
         case ENUM:
            return TypeDescription.createString();
         case FIXED:
            return TypeDescription.createBinary();
         default:
            throw new IllegalStateException(String.format("Unrecognized Avro type: %s", type.getName()));
      }
   }
}
