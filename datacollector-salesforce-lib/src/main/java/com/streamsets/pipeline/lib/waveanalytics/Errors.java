package com.streamsets.pipeline.lib.waveanalytics;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   WAVE_00("A configuration is invalid because: {}"),
   WAVE_01("Specific reason writing record failed: {}"),
   WAVE_02("Exception getting dataflow list: {}"),
   WAVE_03("Exception getting dataflow json: {}"),
   WAVE_04("Exception patching dataflow json: {}"),
   WAVE_05("Exception putting dataflow json: {}"),
   WAVE_06("Could not create dataset"),
   WAVE_07("Could not process partial uploads: {}");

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
      return new Errors[]{WAVE_00, WAVE_01, WAVE_02, WAVE_03, WAVE_04, WAVE_05, WAVE_06, WAVE_07};
   }
}
