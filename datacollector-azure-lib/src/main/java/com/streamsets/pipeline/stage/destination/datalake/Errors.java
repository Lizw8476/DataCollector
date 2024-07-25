package com.streamsets.pipeline.stage.destination.datalake;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   ADLS_00("Invalid directory template expression: '{}'"),
   ADLS_01("Invalid time basis expression: '{}'"),
   ADLS_02("Failed to connect to Azure Data Lake Store: '{}'"),
   ADLS_03("Failed to write to Azure Data Lake Store: '{}'"),
   ADLS_04("Failed to close the stream: '{}'"),
   ADLS_05("The path '{}' already exists."),
   ADLS_06("Invalid setting for idle timeout"),
   ADLS_07("Time basis expression '{}' evaluated to NULL for this record"),
   ADLS_08("Files Suffix contains '/' or starts with '.'"),
   ADLS_09("The maximum records in a file must be a positive integer or zero to opt out of the option"),
   ADLS_10("The late record time limit expression '{}' is invalid: {}"),
   ADLS_11("ExecutionException data generation thread '{}'"),
   ADLS_12("Error while writing to ADLS: {}"),
   ADLS_13("Error while renaming _tmp_ files: {}"),
   ADLS_14("ADLException was thrown with requestID: {}, httpResponsecode: {}, httpResponseMessage: {}, remoteExceptionMessage: {}, remoteExceptionName: {}, remoteExceptionJavaClassName: {}"),
   ADLS_15("Can't resolve credential: {}"),
   ADLS_16("Field '{}' cannot be empty");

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
      return new Errors[]{ADLS_00, ADLS_01, ADLS_02, ADLS_03, ADLS_04, ADLS_05, ADLS_06, ADLS_07, ADLS_08, ADLS_09, ADLS_10, ADLS_11, ADLS_12, ADLS_13, ADLS_14, ADLS_15, ADLS_16};
   }
}
