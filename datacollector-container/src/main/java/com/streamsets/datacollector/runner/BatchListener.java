package com.streamsets.datacollector.runner;

public interface BatchListener {
   void preBatch();

   void postBatch();
}
