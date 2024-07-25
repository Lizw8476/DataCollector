package com.streamsets.pipeline.lib.dirspooler;

public class BadSpoolFileException extends Exception {
   private final String file;
   private final String pos;

   public BadSpoolFileException(String file, String pos, Exception ex) {
      super(ex);
      this.file = file;
      this.pos = pos;
   }

   public String getFile() {
      return this.file;
   }

   public String getPos() {
      return this.pos;
   }
}
