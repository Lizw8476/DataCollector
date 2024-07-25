package com.streamsets.pipeline.lib.parser.net.netflow;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   NETFLOW_00("Invalid version: '{}'"),
   NETFLOW_01("Corrupt packet: {}"),
   NETFLOW_02("Unexpected error: {}"),
   NETFLOW_10("Unrecognized flowset ID of {} (less than 256, but not 0 [template] or 1 [options])"),
   NETFLOW_11("Message field referenced flowset template ID {}, but that was not seen in a template record"),
   NETFLOW_12("Expected single byte field with type ID {}, but it was actually {} bytes"),
   NETFLOW_13("Error parsing IPV6 address ({}): {}"),
   NETFLOW_14("Error parsing IPV4 address from bytes {}: {}"),
   NETFLOW_15("Max template cache size must be a positive number, or -1 to indicate unlimited"),
   NETFLOW_16("Template cache timeout (ms) be a positive number, or -1 to indicate unlimited");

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
      return new Errors[]{NETFLOW_00, NETFLOW_01, NETFLOW_02, NETFLOW_10, NETFLOW_11, NETFLOW_12, NETFLOW_13, NETFLOW_14, NETFLOW_15, NETFLOW_16};
   }
}
