package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   HIVE("Hive"),
   TABLE("Table"),
   ADVANCED("Advanced"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{HIVE, TABLE, ADVANCED, DATA_FORMAT};
   }
}
