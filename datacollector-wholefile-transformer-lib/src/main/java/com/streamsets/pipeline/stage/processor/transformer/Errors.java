package com.streamsets.pipeline.stage.processor.transformer;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   CONVERT_01("Failed to validate record is a whole file data format : {}"),
   CONVERT_02("Directory Path cannot be empty : {}"),
   CONVERT_03("File Name cannot be empty : {}"),
   CONVERT_04("Failed to evaluate expression : {}"),
   CONVERT_05("Directory Path should be absolute : {}"),
   CONVERT_06("Failed to delete old temporary file : {}"),
   CONVERT_07("Failed to get temp file info : {}"),
   CONVERT_08("Error while converting avro record: '{}' at {}"),
   CONVERT_09("Failed to generate header attrs"),
   CONVERT_10("Failed to get Directory Path : {}"),
   CONVERT_11("Failed to get avro file stream : {}");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{CONVERT_01, CONVERT_02, CONVERT_03, CONVERT_04, CONVERT_05, CONVERT_06, CONVERT_07, CONVERT_08, CONVERT_09, CONVERT_10, CONVERT_11};
   }
}
