package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum HttpServerErrors implements ErrorCode {
   HTTP_SERVER_ORIG_00("Port out of range"),
   HTTP_SERVER_ORIG_01("Port not available: {}"),
   HTTP_SERVER_ORIG_07("File does not exist"),
   HTTP_SERVER_ORIG_08("Path is not a file"),
   HTTP_SERVER_ORIG_09("File is not readable by the Data Collector"),
   HTTP_SERVER_ORIG_10("Could not load key store: {}"),
   HTTP_SERVER_ORIG_11("Configuration value is empty"),
   HTTP_SERVER_ORIG_12("Failed to get password for CredentialValue"),
   HTTP_SERVER_ORIG_20("Could not start HTTP server: {}");

   private final String msg;

   private HttpServerErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static HttpServerErrors[] $values() {
      return new HttpServerErrors[]{HTTP_SERVER_ORIG_00, HTTP_SERVER_ORIG_01, HTTP_SERVER_ORIG_07, HTTP_SERVER_ORIG_08, HTTP_SERVER_ORIG_09, HTTP_SERVER_ORIG_10, HTTP_SERVER_ORIG_11, HTTP_SERVER_ORIG_12, HTTP_SERVER_ORIG_20};
   }
}
