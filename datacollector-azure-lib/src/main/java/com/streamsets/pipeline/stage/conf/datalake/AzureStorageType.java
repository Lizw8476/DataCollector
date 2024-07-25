package com.streamsets.pipeline.stage.conf.datalake;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AzureStorageType implements Label {
   ADLSG2("ADLS Gen 2"),
   BLOB("Blob Storage");

   private final String label;

   private AzureStorageType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AzureStorageType[] $values() {
      return new AzureStorageType[]{ADLSG2, BLOB};
   }
}
