package com.streamsets.pipeline.lib.websocket;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   WEB_SOCKET_01("Failed to connect : {}"),
   WEB_SOCKET_02("Invalid Resource URI. Reason : {}"),
   WEB_SOCKET_03("Error when disconnecting WebSocket Client. Reason: {}"),
   WEB_SOCKET_04("Failed to send request data : {}"),
   WEB_SOCKET_05("Unable to retrieve proxy credentials. Reason: {}");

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
      return new Errors[]{WEB_SOCKET_01, WEB_SOCKET_02, WEB_SOCKET_03, WEB_SOCKET_04, WEB_SOCKET_05};
   }
}
