package com.streamsets.stage.config.gcs;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum GoogleErrors implements ErrorCode {
   GOOGLE_00("Invalid Credentials: {}"),
   GOOGLE_01("Could not load file to Google Cloud Storage: {}"),
   GOOGLE_02("Could not delete '{}:{}' file from Google Cloud Storage: {}"),
   GOOGLE_03("Could not get '{}:{}' file from Google Cloud Storage: {}");

   private final String msg;

   private GoogleErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static GoogleErrors[] $values() {
      return new GoogleErrors[]{GOOGLE_00, GOOGLE_01, GOOGLE_02, GOOGLE_03};
   }
}
