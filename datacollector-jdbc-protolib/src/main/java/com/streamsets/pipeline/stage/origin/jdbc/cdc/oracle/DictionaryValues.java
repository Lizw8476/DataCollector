package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.Label;

public enum DictionaryValues implements Label {
   DICT_FROM_ONLINE_CATALOG("Online Catalog"),
   DICT_FROM_REDO_LOGS("Redo Logs");

   private final String label;

   private DictionaryValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DictionaryValues[] $values() {
      return new DictionaryValues[]{DICT_FROM_ONLINE_CATALOG, DICT_FROM_REDO_LOGS};
   }
}
