package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonInt64;
import org.bson.types.ObjectId;

public class BsonInt64Converter extends AtomicConverter {
   public BsonInt64Converter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.LONG, ((BsonInt64)bsonObject).getValue(), attr);
   }

   public String toString(Object bsonObject) {
      return String.valueOf(((BsonInt64)bsonObject).getValue());
   }

   public String encodeOffset(Object bsonObject) {
      return String.valueOf(((BsonInt64)bsonObject).getValue());
   }

   public BsonInt64 decodeOffset(String offset) {
      return new BsonInt64(Long.parseLong(offset));
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.LONG, (field) -> {
         return new BsonInt64(field.getValueAsLong());
      });
      this.registerBsonConverter(Type.INTEGER, (field) -> {
         return new BsonInt64((long)field.getValueAsInteger());
      });
      this.registerBsonConverter(Type.SHORT, (field) -> {
         return new BsonInt64((long)field.getValueAsShort());
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonInt64(Long.parseLong(field.getValueAsString()));
      });
   }
}
