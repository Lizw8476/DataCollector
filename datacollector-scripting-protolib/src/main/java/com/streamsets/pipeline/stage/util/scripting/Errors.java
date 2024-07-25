package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SCRIPTING_00("Scripting engine '{}' not found"),
   SCRIPTING_01("Could not load scripting engine '{}': {}"),
   SCRIPTING_02("Script cannot be empty"),
   SCRIPTING_03("Script failed to compile: '{}'"),
   SCRIPTING_04("Script sent record to error: {}"),
   SCRIPTING_05("Script error while processing record: {}"),
   SCRIPTING_06("Script error while processing batch: {}"),
   SCRIPTING_07("Sending normal record to event stream: {}"),
   SCRIPTING_08("Script error while running init script: {}"),
   SCRIPTING_09("Script error while running destroy script: {}"),
   SCRIPTING_10("Script error in user script: {}"),
   SCRIPTING_11("{} while trying to close engine: {}");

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
      return new Errors[]{SCRIPTING_00, SCRIPTING_01, SCRIPTING_02, SCRIPTING_03, SCRIPTING_04, SCRIPTING_05, SCRIPTING_06, SCRIPTING_07, SCRIPTING_08, SCRIPTING_09, SCRIPTING_10, SCRIPTING_11};
   }
}
