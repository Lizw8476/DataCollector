package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonBoolean;
import org.bson.types.ObjectId;

public class BsonBooleanConverter extends AtomicConverter {
   public BsonBooleanConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.BOOLEAN, ((BsonBoolean)bsonObject).getValue(), attr);
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonBoolean(Boolean.parseBoolean(field.getValueAsString()));
      });
      this.registerBsonConverter(Type.BOOLEAN, (field) -> {
         return new BsonBoolean(field.getValueAsBoolean());
      });
   }
}
