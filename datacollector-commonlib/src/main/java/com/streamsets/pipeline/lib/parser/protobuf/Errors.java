package com.streamsets.pipeline.lib.parser.protobuf;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   PROTOBUF_00("Could not find non-nested message type '{}' in Protobuf Descriptor File '{}'"),
   PROTOBUF_01("Error building FileDescriptor for '{}'. Could not satisfy dependencies."),
   PROTOBUF_02("Descriptor is for a map, but the SDC Record field was a {}"),
   PROTOBUF_03("Unknown Field Descriptor type '{}'"),
   PROTOBUF_04("Record '{}' is missing required protobuf field '{}'"),
   PROTOBUF_05("Error while serializing unknown fields: {}"),
   PROTOBUF_06("Field descriptor file '{}' does not exist."),
   PROTOBUF_07("Descriptor file is not valid: {}"),
   PROTOBUF_08("Error reading FileDescriptorSet: {}"),
   PROTOBUF_09("A MapEntry should only have key and value fields, but found {}"),
   PROTOBUF_10("Error while writing serialized message: {}"),
   PROTOBUF_11("Error while converting value '{}' to type '{}'");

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
      return new Errors[]{PROTOBUF_00, PROTOBUF_01, PROTOBUF_02, PROTOBUF_03, PROTOBUF_04, PROTOBUF_05, PROTOBUF_06, PROTOBUF_07, PROTOBUF_08, PROTOBUF_09, PROTOBUF_10, PROTOBUF_11};
   }
}
