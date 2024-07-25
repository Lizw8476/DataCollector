package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum AvroErrors implements ErrorCode {
   AVRO_GENERATOR_00("Record '{}' is missing required avro field '{}'"),
   AVRO_GENERATOR_01("Error getting default value for avro field '{}' : {}"),
   AVRO_GENERATOR_02("Expected a default value of 'null' but found '{}'"),
   AVRO_GENERATOR_03("Record '{}' is missing required header 'avroSchema'"),
   AVRO_GENERATOR_04("RecordRecord {} has a different schema than is used for the current file. Current schema is '{}' whereas the record schema is '{}'"),
   AVRO_GENERATOR_05("Field type mismatch: Schema field type '{}' Record field type '{}'"),
   AVRO_GENERATOR_06("Can't store value '{}' of type {} in schema '{}': {}"),
   AVRO_GENERATOR_07("Error while writing the Avro Record due to wrong schema : {}");

   private final String msg;

   private AvroErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static AvroErrors[] $values() {
      return new AvroErrors[]{AVRO_GENERATOR_00, AVRO_GENERATOR_01, AVRO_GENERATOR_02, AVRO_GENERATOR_03, AVRO_GENERATOR_04, AVRO_GENERATOR_05, AVRO_GENERATOR_06, AVRO_GENERATOR_07};
   }
}
