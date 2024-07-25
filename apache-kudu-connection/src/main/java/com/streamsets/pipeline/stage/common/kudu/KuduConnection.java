package com.streamsets.pipeline.stage.common.kudu;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Kudu",
   type = "STREAMSETS_KUDU",
   description = "Connects to Kudu",
   version = 1,
   upgraderDef = "upgrader/KuduConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(KuduConnectionGroups.class)
public class KuduConnection {
   public static final String TYPE = "STREAMSETS_KUDU";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Kudu Masters",
      description = "Comma-separated list of \"host:port\" pairs of the masters",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "KUDU"
   )
   public String kuduMaster;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "2",
      min = 0L,
      label = "Maximum Number of Worker Threads",
      description = "Set the maximum number of worker threads. If set to 0, the default (2 * the number of available processors) is used.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int numWorkers;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10000",
      label = "Operation Timeout (milliseconds)",
      min = 0L,
      description = "Default timeout used for user operations (using sessions and scanners). A value of 0 disables the timeout.",
      displayPosition = 25,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int operationTimeout = 10000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "30000",
      label = "Admin Operation Timeout (milliseconds)",
      min = 0L,
      description = "Default timeout used for admin operations (openTable, getTableSchema, connectionRetry). A value of 0 disables the timeout.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int adminOperationTimeout = 30000;
}
