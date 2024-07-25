package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   TAIL_01("At least one directory must be specified"),
   TAIL_02("Could not initialize multi-directory reader: {}"),
   TAIL_03("Invalid data format '{}'"),
   TAIL_04("The same file path (and pattern) cannot be specified more than once: '{}'"),
   TAIL_05("Archive directory cannot be empty"),
   TAIL_06("Archive directory does not exist"),
   TAIL_07("Archive directory path is not a directory"),
   TAIL_08("The configuration for '{}' requires the '{}' token in the '{}' file name"),
   TAIL_09("The configuration for '{}' has an invalid regular expression in the '{}' pattern: {}"),
   TAIL_15("The file path '{}' must have the '{}' token in it"),
   TAIL_16("The configuration for '{}' cannot have the '{}' token in a directory element"),
   TAIL_17("The configuration for '{}' uses 'Files matching a pattern', it cannot have wildcards"),
   TAIL_18("The configuration for '{}' is an invalid expression: {}"),
   TAIL_19("The configuration for '{}' has an invalid 'First File'"),
   TAIL_20("File path cannot be null or empty"),
   TAIL_10("Could not deserialize offset: {}"),
   TAIL_11("Error reading file '{}': {}"),
   TAIL_12("Cannot parse record '{}': {}"),
   TAIL_13("Could not serialize offset: {}"),
   TAIL_14("Could not get file start/end events: {}"),
   TAIL_30("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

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
      return new Errors[]{TAIL_01, TAIL_02, TAIL_03, TAIL_04, TAIL_05, TAIL_06, TAIL_07, TAIL_08, TAIL_09, TAIL_15, TAIL_16, TAIL_17, TAIL_18, TAIL_19, TAIL_20, TAIL_10, TAIL_11, TAIL_12, TAIL_13, TAIL_14, TAIL_30};
   }
}
