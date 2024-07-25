package com.streamsets.pipeline.lib.connection.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;

public class CouchbaseConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "localhost",
      label = "Node List",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      description = "A comma-separated list of one or more Couchbase Cluster nodes",
      group = "COUCHBASE"
   )
   public String nodes;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "2500",
      min = 1L,
      label = "Key-Value Timeout (ms)",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      description = "Maximum execution time for each key/value operation",
      group = "COUCHBASE"
   )
   public long kvTimeout = 2500L;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "5000",
      min = 1L,
      label = "Connect Timeout (ms)",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      description = "Maximum time to wait for connect operations",
      group = "COUCHBASE"
   )
   public long connectTimeout = 5000L;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "25000",
      min = 1L,
      label = "Disconnect Timeout (ms)",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      description = "Maximum grace period for flushing async operations before a bucket is closed",
      group = "COUCHBASE"
   )
   public long disconnectTimeout = 2500L;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Advanced Environment Settings",
      description = "CouchbaseEnvironment settings. Consult the Couchbase Java SDK documentation for available parameters",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "COUCHBASE"
   )
   @ListBeanModel
   public List envConfigs;
}
