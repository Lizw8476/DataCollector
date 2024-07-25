package com.streamsets.pipeline.lib.dirspooler.client;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ArchivingOption implements Label {
   MOVE_TO("Move to another location"),
   COPY_TO("Copy to another location");

   private final String label;

   private ArchivingOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ArchivingOption[] $values() {
      return new ArchivingOption[]{MOVE_TO, COPY_TO};
   }
}
