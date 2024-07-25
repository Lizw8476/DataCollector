package com.streamsets.pipeline.lib.mongodb.atlas.bson;

public class BsonInvalidOffsetTypeException extends IllegalArgumentException {
   private static final long serialVersionUID = -3054683808079409855L;

   public BsonInvalidOffsetTypeException() {
   }

   public BsonInvalidOffsetTypeException(String s) {
      super(s);
   }
}
