package com.streamsets.datacollector.runner;

import java.util.Map;

public interface SourceOffsetTracker {
   boolean isFinished();

   void commitOffset(String var1, String var2);

   Map getOffsets();

   long getLastBatchTime();

   void resetOffset();
}
