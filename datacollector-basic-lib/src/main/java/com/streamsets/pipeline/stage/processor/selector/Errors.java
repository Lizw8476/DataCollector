package com.streamsets.pipeline.stage.processor.selector;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SELECTOR_00("The Stream Selector must include a default output stream"),
   SELECTOR_01("The number of conditions '{}' does not match the number of output streams '{}'"),
   SELECTOR_02("The Stream Selector does not define the output stream '{}' associated with condition '{}'"),
   SELECTOR_03("Invalid condition '{}': {}"),
   SELECTOR_04("Invalid constant '{}': {}"),
   SELECTOR_05("Record '{}' does not match any condition"),
   SELECTOR_06("Record '{}' does not satisfy any condition. Failing the pipeline."),
   SELECTOR_07("The last condition must be 'default'"),
   SELECTOR_08("Define the condition '{}' using the following syntax: ${<condition>}"),
   SELECTOR_09("Error evaluating record '{}' for '{}' condition: {}");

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
      return new Errors[]{SELECTOR_00, SELECTOR_01, SELECTOR_02, SELECTOR_03, SELECTOR_04, SELECTOR_05, SELECTOR_06, SELECTOR_07, SELECTOR_08, SELECTOR_09};
   }
}
