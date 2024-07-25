package com.streamsets.pipeline.lib.generator.delimited;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   DELIMITED_GENERATOR_00("Record '{}' root field should be List or List-Map instead of '{}'"),
   DELIMITED_GENERATOR_01("Record '{}' column '{}' field should be Map instead of '{}'"),
   DELIMITED_GENERATOR_02("The delimiter cannot be a line break"),
   DELIMITED_GENERATOR_03("The quote character and the delimiter cannot be the same ('{}')"),
   DELIMITED_GENERATOR_04("The escape character and the delimiter cannot be the same ('{}')"),
   DELIMITED_GENERATOR_05("The comment start character and the delimiter cannot be the same ('{}')"),
   DELIMITED_GENERATOR_06("The comment start character and the quote character cannot be the same ('{}')"),
   DELIMITED_GENERATOR_07("The comment start and the escape character cannot be the same ('{}')"),
   DELIMITED_GENERATOR_08("No quotes mode set but no escape character is set"),
   DELIMITED_GENERATOR_09("Parameter '{}' cannot be null"),
   DELIMITED_GENERATOR_10("The header contains a duplicate entry: '{}' in {}"),
   DELIMITED_GENERATOR_11("Unexpected Quote Mode value '{}'");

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
      return new Errors[]{DELIMITED_GENERATOR_00, DELIMITED_GENERATOR_01, DELIMITED_GENERATOR_02, DELIMITED_GENERATOR_03, DELIMITED_GENERATOR_04, DELIMITED_GENERATOR_05, DELIMITED_GENERATOR_06, DELIMITED_GENERATOR_07, DELIMITED_GENERATOR_08, DELIMITED_GENERATOR_09, DELIMITED_GENERATOR_10, DELIMITED_GENERATOR_11};
   }
}
