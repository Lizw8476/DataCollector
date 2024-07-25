package com.streamsets.stage.config.local;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum LocalErrors implements ErrorCode {
   LOCAL_01("Could not load file to Local FileSystem: {}"),
   LOCAL_02("Could not delete '{}' file from Local FileSystem: {}"),
   LOCAL_03("Could not initialize Local FileSystem staging in Files Directory '{}': {}"),
   LOCAL_04("Files Directory '{}' does not exist"),
   LOCAL_05("Files Directory '{}' is not a directory"),
   LOCAL_06("Prefix '{}' contains invalid identifier '{}'");

   private final String msg;

   private LocalErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static LocalErrors[] $values() {
      return new LocalErrors[]{LOCAL_01, LOCAL_02, LOCAL_03, LOCAL_04, LOCAL_05, LOCAL_06};
   }
}
