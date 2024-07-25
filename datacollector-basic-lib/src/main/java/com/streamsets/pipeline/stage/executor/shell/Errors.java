package com.streamsets.pipeline.stage.executor.shell;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   SHELL_001("Script execution failed: {}"),
   SHELL_002("Script execution timed out"),
   SHELL_003("Script return non-zero value: {}"),
   SHELL_004("Failure while evaluating timeout: {}"),
   SHELL_005("Invalid timeout value - must be larger then zero: {}");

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
      return new Errors[]{SHELL_001, SHELL_002, SHELL_003, SHELL_004, SHELL_005};
   }
}
