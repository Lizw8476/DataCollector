package com.streamsets.pipeline.stage.origin.sdcipc;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   IPC_ORIG_00("Port out of range"),
   IPC_ORIG_01("Port not available: {}"),
   IPC_ORIG_07("File does not exist"),
   IPC_ORIG_08("Path is not a file"),
   IPC_ORIG_09("File is not readable by the Data Collector"),
   IPC_ORIG_10("Could not load key store: {}"),
   IPC_ORIG_11("Configuration value is empty"),
   IPC_ORIG_20("Could not start IPC server: {}");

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
      return new Errors[]{IPC_ORIG_00, IPC_ORIG_01, IPC_ORIG_07, IPC_ORIG_08, IPC_ORIG_09, IPC_ORIG_10, IPC_ORIG_11, IPC_ORIG_20};
   }
}
