package com.streamsets.datacollector.execution;

public interface PipelineListener {
   void start(String var1, String var2);

   void stop(String var1, String var2, PipelineStatus var3);
}
