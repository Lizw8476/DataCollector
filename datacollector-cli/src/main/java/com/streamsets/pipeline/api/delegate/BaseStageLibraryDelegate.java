package com.streamsets.pipeline.api.delegate;

public class BaseStageLibraryDelegate implements StageLibraryDelegate {
   private StageLibraryDelegate.Context context;

   public void setContext(StageLibraryDelegate.Context context) {
      this.context = context;
   }

   protected StageLibraryDelegate.Context getContext() {
      return this.context;
   }
}
