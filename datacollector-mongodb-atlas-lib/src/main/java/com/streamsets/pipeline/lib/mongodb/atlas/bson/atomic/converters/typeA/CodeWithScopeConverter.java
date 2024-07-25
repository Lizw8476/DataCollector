package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.Document;
import org.bson.types.Code;
import org.bson.types.CodeWithScope;
import org.bson.types.ObjectId;

public class CodeWithScopeConverter extends AtomicConverter {
   public CodeWithScopeConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.STRING, ((Code)bsonObject).getCode(), attr);
   }

   public String toString(Object bsonObject) {
      return ((Code)bsonObject).getCode();
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new CodeWithScope(field.getValueAsString(), new Document());
      });
   }
}
