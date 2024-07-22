package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface ClusterSource extends Source {
   Object put(List var1) throws InterruptedException;

   void completeBatch() throws InterruptedException;

   long getRecordsProduced();

   boolean inErrorState();

   String getName();

   boolean isInBatchMode();

   Map getConfigsToShip();

   int getParallelism() throws IOException, StageException;

   void shutdown();

   void postDestroy();
}
