package com.streamsets.pipeline.stage.connection;

import com.streamsets.pipeline.api.ErrorCode;

public enum OrchestratorConnectionVerifierErrors implements ErrorCode {
   ORCHESTRATOR_CONNECTION_1("Control Hub login failed with status code '{}': {}"),
   ORCHESTRATOR_CONNECTION_2("Control Hub login failed: {}"),
   ORCHESTRATOR_CONNECTION_3("Control Hub login failed: No response was obtained from the login attempt.");

   private final String msg;

   private OrchestratorConnectionVerifierErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static OrchestratorConnectionVerifierErrors[] $values() {
      return new OrchestratorConnectionVerifierErrors[]{ORCHESTRATOR_CONNECTION_1, ORCHESTRATOR_CONNECTION_2, ORCHESTRATOR_CONNECTION_3};
   }
}
