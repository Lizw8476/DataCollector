package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic;

import com.streamsets.pipeline.api.Field;

public interface BsonOperations {
   Field toField(Object var1);

   boolean canConvertFrom(Field.Type var1);

   default boolean canConvertFrom(Field field) {
      return this.canConvertFrom(field.getType());
   }

   default Object toBson(Field field) {
      return null;
   }

   default String toString(Object o) {
      return o.toString();
   }

   default String encodeOffset(Object o) {
      return this.toString(o);
   }

   default Object decodeOffset(String offset) {
      return null;
   }
}
