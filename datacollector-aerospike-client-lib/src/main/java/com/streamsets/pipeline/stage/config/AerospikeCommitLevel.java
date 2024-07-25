package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.Label;

public enum AerospikeCommitLevel implements Label {
   COMMIT_ALL("Commit All"),
   COMMIT_MASTER("Commit Master");

   private final String label;

   private AerospikeCommitLevel(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AerospikeCommitLevel[] $values() {
      return new AerospikeCommitLevel[]{COMMIT_ALL, COMMIT_MASTER};
   }
}
