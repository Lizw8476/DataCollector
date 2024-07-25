package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.types.ObjectId;
import org.bson.types.Symbol;

public class SymbolConverter extends AtomicConverter {
   public SymbolConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.STRING, ((Symbol)bsonObject).getSymbol(), attr);
   }

   public String encodeOffset(Object bsonObject) {
      return ((Symbol)bsonObject).getSymbol();
   }

   public Symbol decodeOffset(String offset) {
      return new Symbol(offset);
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new Symbol(field.getValueAsString());
      });
      this.registerBsonConverter(Type.CHAR, (field) -> {
         return new Symbol(field.getValueAsString());
      });
   }
}
