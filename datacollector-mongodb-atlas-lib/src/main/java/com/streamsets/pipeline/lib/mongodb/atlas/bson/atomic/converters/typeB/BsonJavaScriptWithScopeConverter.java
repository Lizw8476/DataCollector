package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonDocument;
import org.bson.BsonJavaScriptWithScope;
import org.bson.types.ObjectId;

public class BsonJavaScriptWithScopeConverter extends AtomicConverter {
   public BsonJavaScriptWithScopeConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.STRING, ((BsonJavaScriptWithScope)bsonObject).getCode(), attr);
   }

   public String toString(Object bsonObject) {
      return ((BsonJavaScriptWithScope)bsonObject).getCode();
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonJavaScriptWithScope(field.getValueAsString(), new BsonDocument());
      });
   }
}
