package com.streamsets.pipeline.stage.destination.fifo;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   NAMED_PIPE_01("Fifo name cannot be blank"),
   NAMED_PIPE_02("Cannot open fifo '{}'"),
   NAMED_PIPE_03("Exception converting to output format: {}"),
   NAMED_PIPE_04("Error writing to fifo '{}'"),
   NAMED_PIPE_05("Error readingAttributes "),
   NAMED_PIPE_06("'{}' is not a named pipe - it is a file, directory or symlink.");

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
      return new Errors[]{NAMED_PIPE_01, NAMED_PIPE_02, NAMED_PIPE_03, NAMED_PIPE_04, NAMED_PIPE_05, NAMED_PIPE_06};
   }
}
