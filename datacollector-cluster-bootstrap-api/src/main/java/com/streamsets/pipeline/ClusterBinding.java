package com.streamsets.pipeline;

public interface ClusterBinding {
   void init() throws Exception;

   void awaitTermination() throws Exception;

   void close() throws Exception;
}
