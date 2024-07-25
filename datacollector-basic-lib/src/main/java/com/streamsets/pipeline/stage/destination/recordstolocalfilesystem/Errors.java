package com.streamsets.pipeline.stage.destination.recordstolocalfilesystem;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   RECORDFS_00("Max file size '{}' must be zero or greater"),
   RECORDFS_01("Directory '{}' does not exist"),
   RECORDFS_02("Path '{}' is not a directory"),
   RECORDFS_03("Rotation interval '{}' must be greater than zero, it is '{}'"),
   RECORDFS_04("Rotation interval '{}' is not a valid expression"),
   RECORDFS_05("Could not write record to file '{}': {}"),
   RECORDFS_06("Could not rotate file '{}': {}"),
   RECORDFS_07("Could not rotate file '{}': {}"),
   RECORDFS_08("Could not create output directory '{}': {}");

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
      return new Errors[]{RECORDFS_00, RECORDFS_01, RECORDFS_02, RECORDFS_03, RECORDFS_04, RECORDFS_05, RECORDFS_06, RECORDFS_07, RECORDFS_08};
   }
}
