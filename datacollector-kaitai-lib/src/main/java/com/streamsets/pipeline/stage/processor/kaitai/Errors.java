package com.streamsets.pipeline.stage.processor.kaitai;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   KAITAI_01("Only binary array input supported for Kaitai Struct processor"),
   KAITAI_02("Unable to compile the generated java file {}"),
   KAITAI_03("Failed to compile Kaitai template {} with Exception {}"),
   KAITAI_04("Unable to parse binary file"),
   KAITAI_05("Dynamic class not found in location {}"),
   KAITAI_06("Constructor not found for class {}"),
   KAITAI_07("Unable to load class {}"),
   KAITAI_08("Unable to write ksy definition to file {}"),
   KAITAI_09("Only inline and .ksy file input allowed."),
   KAITAI_10(".ksy file not found in location {}"),
   KAITAI_11("Invalid file {} provided, only .ksy files allowed"),
   KAITAI_12("Error compiling KSY file");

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
      return new Errors[]{KAITAI_01, KAITAI_02, KAITAI_03, KAITAI_04, KAITAI_05, KAITAI_06, KAITAI_07, KAITAI_08, KAITAI_09, KAITAI_10, KAITAI_11, KAITAI_12};
   }
}
