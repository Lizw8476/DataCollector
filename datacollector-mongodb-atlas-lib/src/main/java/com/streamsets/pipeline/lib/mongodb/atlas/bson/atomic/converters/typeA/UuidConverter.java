package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import java.util.UUID;
import org.bson.types.ObjectId;

public class UuidConverter extends AtomicConverter {
   public UuidConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.STRING, bsonObject.toString(), attr);
   }

   public String toString(Object bsonObject) {
      return bsonObject.toString();
   }

   public String encodeOffset(Object bsonObject) {
      return bsonObject.toString();
   }

   public UUID decodeOffset(String offset) {
      return UUID.fromString(offset);
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return UUID.fromString(field.getValueAsString());
      });
   }
}
