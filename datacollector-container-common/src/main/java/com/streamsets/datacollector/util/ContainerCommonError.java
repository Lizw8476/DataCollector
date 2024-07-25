package com.streamsets.datacollector.util;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum ContainerCommonError implements ErrorCode {
   CTRCMN_0100("Error evaluating expression {}: {}"),
   CTRCMN_0101("Error parsing expression {}: {}");

   private final String msg;

   private ContainerCommonError(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static ContainerCommonError[] $values() {
      return new ContainerCommonError[]{CTRCMN_0100, CTRCMN_0101};
   }
}
