package com.streamsets.pipeline.lib.lineage;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   JSON_01("Cannot create output directory '{}': {}"),
   JSON_02("Cannot write file '{}': {}"),
   JSON_03("Property '{}' not set in main config file"),
   JSON_04("{} {} elapsed before a lock was acquired. Retrying..."),
   JSON_05("Save interval '{}' is not valid. Use only integers"),
   JSON_06("Dismissing event '{}' for pipeline id '{}' and next events. Thread interrupted while waiting for a lock: {}"),
   JSON_07("Cannot write file '{}': {} {} elapsed before a lock was acquired. Retrying..."),
   JSON_08("Cannot write file '{}': Thread interrupted while waiting for a lock: {}");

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
      return new Errors[]{JSON_01, JSON_02, JSON_03, JSON_04, JSON_05, JSON_06, JSON_07, JSON_08};
   }
}
