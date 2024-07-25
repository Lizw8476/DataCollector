package com.streamsets.pipeline.stage.cloudstorage.executor.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum GroupTab implements Label {
   TASK("Task"),
   CREDENTIALS("Credentials");

   private final String label;

   private GroupTab(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static GroupTab[] $values() {
      return new GroupTab[]{TASK, CREDENTIALS};
   }
}
