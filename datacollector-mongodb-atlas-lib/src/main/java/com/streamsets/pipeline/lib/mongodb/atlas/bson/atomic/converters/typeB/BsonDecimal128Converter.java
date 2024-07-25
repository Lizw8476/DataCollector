package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.math.BigDecimal;
import java.util.Map;
import org.bson.BsonDecimal128;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;

public class BsonDecimal128Converter extends AtomicConverter {
   public BsonDecimal128Converter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.DECIMAL, ((BsonDecimal128)bsonObject).getValue().bigDecimalValue(), attr);
   }

   public String toString(Object bsonObject) {
      return ((BsonDecimal128)bsonObject).getValue().bigDecimalValue().toPlainString();
   }

   public String encodeOffset(Object bsonObject) {
      return ((BsonDecimal128)bsonObject).getValue().bigDecimalValue().toPlainString();
   }

   public BsonDecimal128 decodeOffset(String offset) {
      return new BsonDecimal128(new Decimal128(new BigDecimal(offset)));
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.DECIMAL, (field) -> {
         return new BsonDecimal128(new Decimal128(field.getValueAsDecimal()));
      });
      this.registerBsonConverter(Type.INTEGER, (field) -> {
         return new BsonDecimal128(new Decimal128(field.getValueAsLong()));
      });
      this.registerBsonConverter(Type.LONG, (field) -> {
         return new BsonDecimal128(new Decimal128(field.getValueAsLong()));
      });
      this.registerBsonConverter(Type.FLOAT, (field) -> {
         return new BsonDecimal128(new Decimal128(BigDecimal.valueOf((double)field.getValueAsFloat())));
      });
      this.registerBsonConverter(Type.SHORT, (field) -> {
         return new BsonDecimal128(new Decimal128(field.getValueAsLong()));
      });
      this.registerBsonConverter(Type.DOUBLE, (field) -> {
         return new BsonDecimal128(new Decimal128(BigDecimal.valueOf(field.getValueAsDouble())));
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonDecimal128(new Decimal128(new BigDecimal(field.getValueAsString())));
      });
   }
}
