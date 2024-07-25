package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

import com.streamsets.pipeline.api.Label;

public enum SessionScope implements Label {
   ROOT("Root", 0),
   OWNER("Owner", 1),
   MONITOR("Monitor", 2),
   LARGE_OBJECT("Large", 3);

   private final String label;
   public final int scope;
   public final String comment;

   private SessionScope(String label, int scope) {
      this.label = label;
      this.scope = scope;
      this.comment = "/* " + this.scope + " */";
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SessionScope[] $values() {
      return new SessionScope[]{ROOT, OWNER, MONITOR, LARGE_OBJECT};
   }
}
