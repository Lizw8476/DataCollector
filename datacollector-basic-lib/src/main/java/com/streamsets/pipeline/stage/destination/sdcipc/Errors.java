package com.streamsets.pipeline.stage.destination.sdcipc;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   IPC_DEST_00("host:port list cannot be empty"),
   IPC_DEST_01("host:port cannot be NULL"),
   IPC_DEST_02("Invalid 'hostname/IPv4:port' or '[IPv6]:port - '{}': {}"),
   IPC_DEST_03("Could not reach host '{}': {}"),
   IPC_DEST_04("Port '{}' out of range, valid range '1-65535'"),
   IPC_DEST_05("Invalid port number in '{}': {}"),
   IPC_DEST_06("There cannot be duplicate host:port values"),
   IPC_DEST_07("File does not exist"),
   IPC_DEST_08("Path is not a file"),
   IPC_DEST_09("File is not readable by the Data Collector"),
   IPC_DEST_10("Could not load trust certificates: {}"),
   IPC_DEST_11("Configuration value is empty"),
   IPC_DEST_12("HOST:PORT '{}' is not an SDC RPC end point"),
   IPC_DEST_15("Could not connect to any SDC RPC destination: {}"),
   IPC_DEST_20("Could not transmit: {}");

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
      return new Errors[]{IPC_DEST_00, IPC_DEST_01, IPC_DEST_02, IPC_DEST_03, IPC_DEST_04, IPC_DEST_05, IPC_DEST_06, IPC_DEST_07, IPC_DEST_08, IPC_DEST_09, IPC_DEST_10, IPC_DEST_11, IPC_DEST_12, IPC_DEST_15, IPC_DEST_20};
   }
}
