package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.couchbase.CouchbaseConfigBean;
import java.util.List;

public class CouchbaseSourceConfigBean extends CouchbaseConfigBean {
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.BASIC,
      type = Type.MODEL,
      label = "Buckets",
      description = "Buckets to read from",
      displayPosition = 20,
      group = "COUCHBASE"
   )
   @ListBeanModel
   public List locationConfigList;
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.ADVANCED,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Queries Per Second",
      description = "Number of queries that can be run per second by this source. Set to zero for no limit.",
      displayPosition = 90,
      group = "COUCHBASE",
      min = 0L,
      max = 2147483647L
   )
   public int queriesPerSecond;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (records)",
      description = "Max number of records per batch",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "COUCHBASE",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of concurrent threads that will be generating data in parallel.",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "COUCHBASE",
      min = 1L,
      max = 2147483647L
   )
   public int numThreads;
}
