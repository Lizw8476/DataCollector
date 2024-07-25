package com.streamsets.pipeline.api.ext.io;

import java.io.IOException;

public class ObjectLengthException extends IOException {
   private final long readerOffset;

   public ObjectLengthException(String message, long offset) {
      super(message);
      this.readerOffset = offset;
   }

   public long getOffset() {
      return this.readerOffset;
   }
}
