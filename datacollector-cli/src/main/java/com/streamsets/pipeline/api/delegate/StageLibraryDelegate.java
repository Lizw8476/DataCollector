package com.streamsets.pipeline.api.delegate;

public interface StageLibraryDelegate {
   void setContext(Context var1);

   public interface Context {
      String getConfig(String var1);
   }
}
