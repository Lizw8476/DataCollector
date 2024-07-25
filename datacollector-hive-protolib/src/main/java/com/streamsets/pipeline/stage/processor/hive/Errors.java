package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   HIVE_METADATA_01("Value Expression for partition value is missing"),
   HIVE_METADATA_02("Record is missing necessary data {}"),
   HIVE_METADATA_03("Failed validation on {} : Invalid character for Hive '{}'"),
   HIVE_METADATA_04("Invalid time basis expression '{}': {}"),
   HIVE_METADATA_05("{} is missing in the configuration file"),
   HIVE_METADATA_06("{} is required for external table"),
   HIVE_METADATA_07("Invalid value {} for {} in field {}, minimum: {}, maximum: 38"),
   HIVE_METADATA_08("Invalid value {} for scale in field {}, should be less than or equal to precision's value: {}"),
   HIVE_METADATA_09("Invalid type for partition: {}"),
   HIVE_METADATA_10("Unsupported character to use for partition value: {}"),
   HIVE_METADATA_11("Invalid comment for column '{}': {}"),
   HIVE_METADATA_12("Cannot evaluate expression '{}' for record '{}': {}");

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
      return new Errors[]{HIVE_METADATA_01, HIVE_METADATA_02, HIVE_METADATA_03, HIVE_METADATA_04, HIVE_METADATA_05, HIVE_METADATA_06, HIVE_METADATA_07, HIVE_METADATA_08, HIVE_METADATA_09, HIVE_METADATA_10, HIVE_METADATA_11, HIVE_METADATA_12};
   }
}
