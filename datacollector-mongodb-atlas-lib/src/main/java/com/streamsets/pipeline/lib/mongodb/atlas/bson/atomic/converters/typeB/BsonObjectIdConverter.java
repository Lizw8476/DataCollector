package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.DateTimeHelper;
import java.util.Map;
import org.bson.BsonObjectId;
import org.bson.types.ObjectId;

public class BsonObjectIdConverter extends AtomicConverter {
   public BsonObjectIdConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attributes = this.initFieldHeader();
      ObjectId oid = ((BsonObjectId)bsonObject).getValue();
      attributes.put(BsonAttributes.TIMESTAMP.label, Integer.toString(oid.getTimestamp()));
      attributes.put(BsonAttributes.DATE.label, DateTimeHelper.toFormattedString(oid.getDate()));
      return Field.create(Type.STRING, oid.toString(), attributes);
   }

   public String toString(Object bsonObject) {
      return ((BsonObjectId)bsonObject).getValue().toString();
   }

   public String encodeOffset(Object bsonObject) {
      return ((BsonObjectId)bsonObject).getValue().toHexString();
   }

   public BsonObjectId decodeOffset(String offset) {
      ObjectId offsetObject;
      try {
         offsetObject = new ObjectId(DateTimeHelper.toDate(offset));
      } catch (IllegalArgumentException var4) {
         offsetObject = new ObjectId(offset);
      }

      return new BsonObjectId(offsetObject);
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new BsonObjectId(new ObjectId(field.getValueAsString()));
      });
   }
}
