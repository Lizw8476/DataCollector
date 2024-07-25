package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonInt32;
import org.bson.types.ObjectId;

public class BsonInt32Converter extends AtomicConverter {
   public BsonInt32Converter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.INTEGER, ((BsonInt32)bsonObject).getValue(), attr);
   }

   public String toString(Object bsonObject) {
      return String.valueOf(((BsonInt32)bsonObject).getValue());
   }

   public String encodeOffset(Object bsonObject) {
      return String.valueOf(((BsonInt32)bsonObject).getValue());
   }

   public BsonInt32 decodeOffset(String offset) {
      return new BsonInt32(Integer.parseInt(offset));
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.INTEGER, (field) -> {
         return new BsonInt32(field.getValueAsInteger());
      });
      this.registerBsonConverter(Type.SHORT, (field) -> {
         return new BsonInt32(field.getValueAsShort());
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonInt32(Integer.parseInt(field.getValueAsString()));
      });
   }
}
