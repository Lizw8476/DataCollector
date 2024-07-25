package com.streamsets.pipeline.stage.origin.tcp;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   TCP_00("Cannot bind to port {}: {}"),
   TCP_01("Unknown TCP mode: {}"),
   TCP_02("No ports specified"),
   TCP_03("Port '{}' is invalid"),
   TCP_04("Insufficient permissions to listen on privileged port {}"),
   TCP_05("Native transports for TCP server are not available on your platform."),
   TCP_06("Failing pipeline on error as per stage configuration: {}"),
   TCP_07("{} thrown in Netty channel pipeline: {}"),
   TCP_08("DataParserException thrown in Netty channel pipeline from DataFormatParserDecoder: {}"),
   TCP_09("No addresses available for TCP server to listen on"),
   TCP_10("Unrecognized charset: {}"),
   TCP_20("Unknown Syslog message framing mode: {}"),
   TCP_30("Invalid expression \"{}\" for record processed ack message: {}"),
   TCP_31("Invalid expression \"{}\" for batch completed ack message: {}"),
   TCP_35("Error evaluating {} expression: {}"),
   TCP_36("Record sent to next stage but got an exception when evaluating '{}' expression to send client response: {}"),
   TCP_40("Empty result (i.e. length of bytes was zero) after interpreting separator"),
   TCP_41("Separator string expression was not specified"),
   TCP_300("Avro IPC requires exactly one port"),
   TCP_301("Exception caught parsing data within Flume Avro IPC pipeline: {}");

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
      return new Errors[]{TCP_00, TCP_01, TCP_02, TCP_03, TCP_04, TCP_05, TCP_06, TCP_07, TCP_08, TCP_09, TCP_10, TCP_20, TCP_30, TCP_31, TCP_35, TCP_36, TCP_40, TCP_41, TCP_300, TCP_301};
   }
}
