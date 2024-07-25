package com.streamsets.pipeline.stage.processor.controlHub;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum ControlHubApiErrors implements ErrorCode {
   CONTROL_HUB_API_01("Failed to connect to Control Hub URL: {}"),
   CONTROL_HUB_API_02("Control Hub Login failed, status code '{}': {}"),
   CONTROL_HUB_API_03("The base url can not contain ELs");

   private final String msg;

   private ControlHubApiErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static ControlHubApiErrors[] $values() {
      return new ControlHubApiErrors[]{CONTROL_HUB_API_01, CONTROL_HUB_API_02, CONTROL_HUB_API_03};
   }
}
