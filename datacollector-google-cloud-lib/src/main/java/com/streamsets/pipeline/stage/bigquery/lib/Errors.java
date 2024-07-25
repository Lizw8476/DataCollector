package com.streamsets.pipeline.stage.bigquery.lib;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   BIGQUERY_00("Query Job exceeded timeout."),
   BIGQUERY_02("Query Job execution error: '{}'"),
   BIGQUERY_04("Credentials file '{}' not found"),
   BIGQUERY_05("Error reading credentials file"),
   BIGQUERY_10("Error evaluating expression for the record. Reason : {}"),
   BIGQUERY_11("Error inserting record. Reasons : {}, Messages : {}"),
   BIGQUERY_12("Unsupported field '{}' of type '{}'"),
   BIGQUERY_13("Big Query insert failed. Reason : {}"),
   BIGQUERY_14("Empty row generated for the record"),
   BIGQUERY_15("Error evaluated Row Id, value evaluates to empty"),
   BIGQUERY_16("Root field of record should be a Map or a List Map"),
   BIGQUERY_17("Data set '{}' or Table '{}' does not exist in Big Query under project '{}'"),
   BIGQUERY_18("Big Query getTable failed. Reason : '{}'"),
   BIGQUERY_19("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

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
      return new Errors[]{BIGQUERY_00, BIGQUERY_02, BIGQUERY_04, BIGQUERY_05, BIGQUERY_10, BIGQUERY_11, BIGQUERY_12, BIGQUERY_13, BIGQUERY_14, BIGQUERY_15, BIGQUERY_16, BIGQUERY_17, BIGQUERY_18, BIGQUERY_19};
   }
}
