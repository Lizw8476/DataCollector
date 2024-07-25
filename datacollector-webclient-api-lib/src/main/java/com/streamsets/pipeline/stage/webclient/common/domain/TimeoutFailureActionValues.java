package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.webclient.common.model.ReactionHandling;

public enum TimeoutFailureActionValues implements Label {
   Record("Generate Output Record", ReactionHandling.Record),
   Error("Generate Error Record", ReactionHandling.Error),
   Abort("Abort Pipeline", ReactionHandling.Abort),
   Default("Default Timeout Action");

   private final String label;
   private final ReactionHandling handling;

   private TimeoutFailureActionValues(String label) {
      this(label, null);
   }

   private TimeoutFailureActionValues(String label, ReactionHandling handling) {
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
   private static TimeoutFailureActionValues[] $values() {
      return new TimeoutFailureActionValues[]{Record, Error, Abort, Default};
   }
}
