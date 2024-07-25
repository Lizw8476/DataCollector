package com.streamsets.pipeline.lib.offset;

public class OffsetException extends Exception {
   public OffsetException() {
   }

   public OffsetException(Exception exception) {
      super(exception);
   }
}
