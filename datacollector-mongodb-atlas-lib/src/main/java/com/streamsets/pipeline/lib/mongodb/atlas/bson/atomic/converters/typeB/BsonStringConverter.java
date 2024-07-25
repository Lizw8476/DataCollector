package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonString;
import org.bson.types.ObjectId;

public class BsonStringConverter extends AtomicConverter {
   public BsonStringConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.STRING, ((BsonString)bsonObject).getValue(), attr);
   }

   public String toString(Object bsonObject) {
      return ((BsonString)bsonObject).getValue();
   }

   public String encodeOffset(Object bsonObject) {
      return ((BsonString)bsonObject).getValue();
   }

   public BsonString decodeOffset(String offset) {
      return new BsonString(offset);
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonString(field.getValueAsString());
      });
      this.registerBsonConverter(Type.CHAR, (field) -> {
         return new BsonString(field.getValueAsString());
      });
   }
}
