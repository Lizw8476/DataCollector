package com.streamsets.pipeline.stage.origin.omniture;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   OMNITURE_00("Cannot parse record '{}': {}"),
   OMNITURE_01("Error fetching resource. {}"),
   OMNITURE_02("Error while fetching report ID {}: {}"),
   OMNITURE_03("Report Description is not valid JSON"),
   OMNITURE_04("Can't resolve credential {}: {}"),
   OMNITURE_05("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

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
      return new Errors[]{OMNITURE_00, OMNITURE_01, OMNITURE_02, OMNITURE_03, OMNITURE_04, OMNITURE_05};
   }
}
