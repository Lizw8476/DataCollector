package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum InitScriptType implements Label {
   DBFS_PIPELINE("DBFS from pipeline"),
   DBFS_LOCATION("DBFS from location"),
   S3_LOCATION("S3 from location"),
   ABFSS_LOCATION("ABFSS from location");

   private final String label;

   private InitScriptType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static InitScriptType[] $values() {
      return new InitScriptType[]{DBFS_PIPELINE, DBFS_LOCATION, S3_LOCATION, ABFSS_LOCATION};
   }
}
