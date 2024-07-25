package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum DataFormatGroups implements Label {
   DATA_FORMAT("Data Format");

   private final String label;

   private DataFormatGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DataFormatGroups[] $values() {
      return new DataFormatGroups[]{DATA_FORMAT};
   }
}
