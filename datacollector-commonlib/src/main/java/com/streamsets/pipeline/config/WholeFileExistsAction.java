package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.Label;

public enum WholeFileExistsAction implements Label {
   TO_ERROR("Send to Error", com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction.TO_ERROR),
   OVERWRITE("Overwrite", com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction.OVERWRITE);

   private final String label;
   private final com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction api;

   private WholeFileExistsAction(String label, com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction api) {
      this.label = label;
      this.api = api;
   }

   public String getLabel() {
      return this.label;
   }

   public com.streamsets.pipeline.api.service.dataformats.WholeFileExistsAction toApi() {
      return this.api;
   }

   // $FF: synthetic method
   private static WholeFileExistsAction[] $values() {
      return new WholeFileExistsAction[]{TO_ERROR, OVERWRITE};
   }
}
