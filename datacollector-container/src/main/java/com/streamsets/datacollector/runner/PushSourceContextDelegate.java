package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.BatchContext;

public interface PushSourceContextDelegate {
   BatchContext startBatch(BatchTimeCorrector var1);

   boolean processBatch(BatchContext var1, String var2, String var3);

   void commitOffset(String var1, String var2);
}
