package com.streamsets.pipeline.stage.lib.kudu;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   KUDU_00("Cannot connect to Kudu. Please verify the master(s) are running and accessible at '{}'"),
   KUDU_01("Table '{}' does not exist"),
   KUDU_02("Parameter is not valid"),
   KUDU_03("Errors while interacting with Kudu: {}"),
   KUDU_04("Column or field '{}' is not type '{}'"),
   KUDU_05("Column '{}' does not exist"),
   KUDU_06("Column '{}' mapped from field '{}' is not nullable"),
   KUDU_08("Row '{}' already exists"),
   KUDU_09("Field '{}' does not match destination type '{}': {}"),
   KUDU_10("Column/field '{}' is type '{}' which doesn't have an associated StreamSets type"),
   KUDU_11("Stage not initialized correctly, cannot write batch"),
   KUDU_12("Invalid table name template expression '{}': {}"),
   KUDU_13("Operation not supported: {}"),
   KUDU_14("Unknown action for unsupported operation: {}"),
   KUDU_15("Row key '{}' not found for table '{}'"),
   KUDU_30("Column mappings must be specified for lookup processor"),
   KUDU_31("No rows found"),
   KUDU_32("Primary key field '{}' not found in record"),
   KUDU_33("Unsupported column type: {}"),
   KUDU_34("Primary key '{}' is not configured in Key Column Mapping"),
   KUDU_35("Missing a value for column '{}'");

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
      return new Errors[]{KUDU_00, KUDU_01, KUDU_02, KUDU_03, KUDU_04, KUDU_05, KUDU_06, KUDU_08, KUDU_09, KUDU_10, KUDU_11, KUDU_12, KUDU_13, KUDU_14, KUDU_15, KUDU_30, KUDU_31, KUDU_32, KUDU_33, KUDU_34, KUDU_35};
   }
}
