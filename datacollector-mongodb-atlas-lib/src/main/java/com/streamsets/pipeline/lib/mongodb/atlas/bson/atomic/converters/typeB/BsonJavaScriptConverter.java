package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonJavaScript;
import org.bson.types.ObjectId;

public class BsonJavaScriptConverter extends AtomicConverter {
   public BsonJavaScriptConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.STRING, ((BsonJavaScript)bsonObject).getCode(), attr);
   }

   public String toString(Object bsonObject) {
      return ((BsonJavaScript)bsonObject).getCode();
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonJavaScript(field.getValueAsString());
      });
   }
}
