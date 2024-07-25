package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   HASH_00("Error creating message digest for {}: {}"),
   HASH_01("The record '{}' has the following issues: fields '{}' do not exist, fields '{}' include null values, fields '{}' are of type Map or List"),
   HASH_02("Error processing does not support wild cards."),
   HASH_03("Atleast one of Target Field or Record Header should be specified."),
   HASH_04("No Hashing Configuration Specified"),
   HASH_05("Field with datatype {} cannot be converted to a Map.");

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
      return new Errors[]{HASH_00, HASH_01, HASH_02, HASH_03, HASH_04, HASH_05};
   }
}
