package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.webclient.common.model.ReactionHandling;

public enum StatusFailureActionValues implements Label {
   Record("Generate Output Record", ReactionHandling.Record),
   Error("Generate Error Record", ReactionHandling.Error),
   Abort("Abort Pipeline", ReactionHandling.Abort),
   Default("Apply Default Status Action", ReactionHandling.Default);

   private final String label;
   private final ReactionHandling handling;

   private StatusFailureActionValues(String label, ReactionHandling handling) {
      this.label = label;
      this.handling = handling;
   }

   public String getLabel() {
      return this.label;
   }

   public ReactionHandling getHandling() {
      return this.handling;
   }

   // $FF: synthetic method
   private static StatusFailureActionValues[] $values() {
      return new StatusFailureActionValues[]{Record, Error, Abort, Default};
   }
}
