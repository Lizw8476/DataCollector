package com.streamsets.pipeline.stage.kinetica;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   KINETICA_00("Error connecting to Kinetica database: {}"),
   KINERICA_01("Error getting schema for Kinetica table: {}"),
   KINETICA_02("Error creating Kinetica BulkInserter: {}"),
   KINETICA_03("Error writing Kinetica record: {}"),
   KINETICA_04("Kinetica BulkInserter Insert Error: {}");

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
      return new Errors[]{KINETICA_00, KINERICA_01, KINETICA_02, KINETICA_03, KINETICA_04};
   }
}
