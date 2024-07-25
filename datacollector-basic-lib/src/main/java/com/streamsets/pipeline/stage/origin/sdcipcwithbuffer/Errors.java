package com.streamsets.pipeline.stage.origin.sdcipcwithbuffer;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   IPC_ORIG_W_BUFFER_00("Error while polling fragment queue: {}"),
   IPC_ORIG_W_BUFFER_01("Error while parsing fragment: {}");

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
      return new Errors[]{IPC_ORIG_W_BUFFER_00, IPC_ORIG_W_BUFFER_01};
   }
}
