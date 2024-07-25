package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonSymbol;
import org.bson.types.ObjectId;

public class BsonSymbolConverter extends AtomicConverter {
   public BsonSymbolConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.STRING, ((BsonSymbol)bsonObject).getSymbol(), attr);
   }

   public String encodeOffset(Object bsonObject) {
      return ((BsonSymbol)bsonObject).getSymbol();
   }

   public BsonSymbol decodeOffset(String offset) {
      return new BsonSymbol(offset);
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonSymbol(field.getValueAsString());
      });
      this.registerBsonConverter(Type.CHAR, (field) -> {
         return new BsonSymbol(field.getValueAsString());
      });
   }
}
