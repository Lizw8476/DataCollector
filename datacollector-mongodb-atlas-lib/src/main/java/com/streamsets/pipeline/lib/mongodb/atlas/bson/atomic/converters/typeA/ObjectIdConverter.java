package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.DateTimeHelper;
import java.util.Map;
import org.bson.types.ObjectId;

public class ObjectIdConverter extends AtomicConverter {
   public ObjectIdConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attributes = this.initFieldHeader();
      ObjectId oid = (ObjectId)bsonObject;
      attributes.put(BsonAttributes.TIMESTAMP.label, Integer.toString(oid.getTimestamp()));
      attributes.put(BsonAttributes.DATE.label, DateTimeHelper.toFormattedString(oid.getDate()));
      return Field.create(Type.STRING, oid.toString(), attributes);
   }

   public String encodeOffset(Object bsonObject) {
      return ((ObjectId)bsonObject).toHexString();
   }

   public ObjectId decodeOffset(String offset) {
      ObjectId offsetObject;
      try {
         offsetObject = new ObjectId(DateTimeHelper.toDate(offset));
      } catch (IllegalArgumentException var4) {
         offsetObject = new ObjectId(offset);
      }

      return offsetObject;
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new ObjectId(field.getValueAsString());
      });
   }
}
