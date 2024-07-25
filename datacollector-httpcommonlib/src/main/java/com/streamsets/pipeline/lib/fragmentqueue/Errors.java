package com.streamsets.pipeline.lib.fragmentqueue;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   FRAGMENT_CACHE_WRITER_00("Could not delete file '{}'"),
   FRAGMENT_CACHE_WRITER_01("Could not create queue file '{}'");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{FRAGMENT_CACHE_WRITER_00, FRAGMENT_CACHE_WRITER_01};
   }
}
