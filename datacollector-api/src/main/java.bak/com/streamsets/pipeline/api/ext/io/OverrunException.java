package com.streamsets.pipeline.api.ext.io;

import java.io.IOException;

public class OverrunException extends IOException {
   private final long offset;

   public OverrunException(String message, long offset) {
      this(message, offset, null);
   }

   public OverrunException(String message, long offset, Throwable parent) {
      super(message, parent);
      this.offset = offset;
   }

   public long getStreamOffset() {
      return this.offset;
   }
}
