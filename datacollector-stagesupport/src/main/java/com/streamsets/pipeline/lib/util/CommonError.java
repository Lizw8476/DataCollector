package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum CommonError implements ErrorCode {
   CMN_0100("Unsupported field type '{}' with value '{}' encountered in record '{}'"),
   CMN_0101("Error converting record '{}' to string: {}"),
   CMN_0102("Field Path to Column Name mapping must be configured to convert records to CSV."),
   CMN_0103("Error converting record '{}' to string: {}"),
   CMN_0104("Error evaluating expression {}: {}"),
   CMN_0105("Error parsing expression {}: {}"),
   CMN_0106("Error resolving union for SDC Type {} (java class {}) against schema {}: {}");

   private final String msg;

   private CommonError(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static CommonError[] $values() {
      return new CommonError[]{CMN_0100, CMN_0101, CMN_0102, CMN_0103, CMN_0104, CMN_0105, CMN_0106};
   }
}
