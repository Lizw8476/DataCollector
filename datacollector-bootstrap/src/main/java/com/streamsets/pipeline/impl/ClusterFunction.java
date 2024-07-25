package com.streamsets.pipeline.impl;

import java.io.Serializable;
import java.util.Iterator;
import java.util.List;

public interface ClusterFunction extends Serializable {
   Iterator startBatch(List var1) throws Exception;

   void setSparkProcessorCount(int var1);

   Iterator forwardTransformedBatch(Iterator var1, int var2) throws Exception;

   void writeErrorRecords(Iterator var1, int var2) throws Exception;

   void shutdown() throws Exception;
}
