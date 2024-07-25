package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonDouble;
import org.bson.types.ObjectId;

public class BsonDoubleConverter extends AtomicConverter {
   public BsonDoubleConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.DOUBLE, ((BsonDouble)bsonObject).getValue(), attr);
   }

   public String toString(Object bsonObject) {
      return String.valueOf(((BsonDouble)bsonObject).getValue());
   }

   public String encodeOffset(Object bsonObject) {
      return String.valueOf(((BsonDouble)bsonObject).doubleValue());
   }

   public BsonDouble decodeOffset(String offset) {
      return new BsonDouble(Double.parseDouble(offset));
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.DECIMAL, (field) -> {
         return new BsonDouble(field.getValueAsDecimal().doubleValue());
      });
      this.registerBsonConverter(Type.INTEGER, (field) -> {
         return new BsonDouble((double)field.getValueAsLong());
      });
      this.registerBsonConverter(Type.LONG, (field) -> {
         return new BsonDouble((double)field.getValueAsLong());
      });
      this.registerBsonConverter(Type.FLOAT, (field) -> {
         return new BsonDouble((double)field.getValueAsFloat());
      });
      this.registerBsonConverter(Type.SHORT, (field) -> {
         return new BsonDouble((double)field.getValueAsLong());
      });
      this.registerBsonConverter(Type.DOUBLE, (field) -> {
         return new BsonDouble(field.getValueAsDouble());
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonDouble(Double.parseDouble(field.getValueAsString()));
      });
   }
}
