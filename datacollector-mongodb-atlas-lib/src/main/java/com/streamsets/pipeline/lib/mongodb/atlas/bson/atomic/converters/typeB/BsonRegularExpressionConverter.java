package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.Map;
import org.bson.BsonRegularExpression;
import org.bson.types.ObjectId;

public class BsonRegularExpressionConverter extends AtomicConverter {
   public BsonRegularExpressionConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      BsonRegularExpression re = (BsonRegularExpression)bsonObject;
      attr.put(BsonAttributes.OPTIONS.label, re.getOptions());
      return Field.create(Type.STRING, re.getPattern(), attr);
   }

   public String toString(Object bsonObject) {
      BsonRegularExpression re = (BsonRegularExpression)bsonObject;
      return String.format("/%s/%s", re.getPattern(), re.getOptions());
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         String options = field.getAttribute(BsonAttributes.OPTIONS.label);
         String pattern = field.getValueAsString();
         return new BsonRegularExpression(pattern, options);
      });
   }
}
