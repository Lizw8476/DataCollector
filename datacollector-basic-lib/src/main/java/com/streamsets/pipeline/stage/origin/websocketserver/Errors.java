package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   WEB_SOCKET_SERVER_PUSH_00("Max request size '{}MB' exceeds limit '{}MB'");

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
      return new Errors[]{WEB_SOCKET_SERVER_PUSH_00};
   }
}
