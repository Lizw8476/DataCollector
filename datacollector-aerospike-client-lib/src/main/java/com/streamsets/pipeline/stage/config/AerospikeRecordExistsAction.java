package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.Label;

public enum AerospikeRecordExistsAction implements Label {
   CREATE_ONLY("Only Create Record"),
   REPLACE("Create or Replace Record"),
   REPLACE_ONLY("Only Replace Record"),
   UPDATE("Create or Update Record"),
   UPDATE_ONLY("Only Update Record");

   private final String label;

   private AerospikeRecordExistsAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AerospikeRecordExistsAction[] $values() {
      return new AerospikeRecordExistsAction[]{CREATE_ONLY, REPLACE, REPLACE_ONLY, UPDATE, UPDATE_ONLY};
   }
}
