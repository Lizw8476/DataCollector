package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   UDP_00("Cannot bind to port {}: {}"),
   UDP_01("Unknown data format: {}"),
   UDP_02("No ports specified"),
   UDP_03("Port '{}' is invalid"),
   UDP_04("Charset '{}' is not supported"),
   UDP_05("collectd Types DB '{}' not found"),
   UDP_06("collectd Auth File '{}' not found"),
   UDP_07("Insufficient permissions to listen on privileged port {}"),
   UDP_08("Multithreaded UDP server is not available on your platform."),
   UDP_09("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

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
      return new Errors[]{UDP_00, UDP_01, UDP_02, UDP_03, UDP_04, UDP_05, UDP_06, UDP_07, UDP_08, UDP_09};
   }
}
