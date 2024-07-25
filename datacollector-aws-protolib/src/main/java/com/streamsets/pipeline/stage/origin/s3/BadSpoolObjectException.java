package com.streamsets.pipeline.stage.origin.s3;

public class BadSpoolObjectException extends Exception {
   private final String object;
   private final String pos;

   public BadSpoolObjectException(String object, String pos, Exception ex) {
      super(ex);
      this.object = object;
      this.pos = pos;
   }

   public String getObject() {
      return this.object;
   }

   public String getPos() {
      return this.pos;
   }
}
