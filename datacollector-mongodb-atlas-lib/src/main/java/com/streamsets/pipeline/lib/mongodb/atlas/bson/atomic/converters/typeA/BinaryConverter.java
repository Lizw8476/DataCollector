package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.bson.types.Binary;
import org.bson.types.ObjectId;

public class BinaryConverter extends AtomicConverter {
   public BinaryConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.BYTE_ARRAY, ((Binary)bsonObject).getData(), attr);
   }

   public String toString(Object bsonObject) {
      return Base64.getEncoder().encodeToString(((Binary)bsonObject).getData());
   }

   public String encodeOffset(Object bsonObject) {
      return Base64.getEncoder().encodeToString(((Binary)bsonObject).getData());
   }

   public Binary decodeOffset(String offset) {
      return new Binary(Base64.getDecoder().decode(offset));
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.BYTE_ARRAY, (field) -> {
         return new Binary(field.getValueAsByteArray());
      });
      this.registerBsonConverter(Type.BYTE, (field) -> {
         return new Binary(new byte[]{field.getValueAsByte()});
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         return new Binary(field.getValueAsString().getBytes(StandardCharsets.UTF_8));
      });
      this.registerBsonConverter(Type.CHAR, (field) -> {
         return new Binary(field.getValueAsString().getBytes(StandardCharsets.UTF_8));
      });
   }
}
