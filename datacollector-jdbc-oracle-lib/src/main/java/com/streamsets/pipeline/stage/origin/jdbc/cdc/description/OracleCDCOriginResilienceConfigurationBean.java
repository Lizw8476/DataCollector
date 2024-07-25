package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import java.util.ArrayList;
import java.util.List;

public class OracleCDCOriginResilienceConfigurationBean {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Database Reconnect Interval (ms)",
      description = "Time to wait between successive database connect tries when failing.",
      displayPosition = 10,
      group = "RESILIENCE",
      defaultValue = "${5 * SECONDS * 1000}",
      min = 1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int databaseReconnectInterval;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Database Reconnect Tries",
      description = "Number of times connecting to the database will be tried.",
      displayPosition = 20,
      group = "RESILIENCE",
      defaultValue = "10",
      min = 0L,
      max = 2147483647L
   )
   public int databaseReconnectTries;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "LogMiner Session Restart Interval (ms)",
      description = "Time to wait between successive LogMiner session start tries when failing.",
      displayPosition = 30,
      group = "RESILIENCE",
      defaultValue = "${10 * SECONDS * 1000}",
      min = 1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int logminerSessionRestartInterval;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "LogMiner Session Restart Tries",
      description = "Number of times starting a LogMiner session will be tried.",
      displayPosition = 40,
      group = "RESILIENCE",
      defaultValue = "6",
      min = 0L,
      max = 2147483647L
   )
   public int logminerSessionRestartTries;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Wait Time Before Session Start (ms)",
      description = "Time to wait before starting a LogMiner session once the necessary logs have been set up.",
      displayPosition = 50,
      group = "RESILIENCE",
      defaultValue = "${1 * SECONDS * 1000}",
      min = 0L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int waitTimeBeforeStart;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Wait Time After Session Start (ms)",
      description = "Time to wait before querying LogMiner contents once a LogMiner session has been started.",
      displayPosition = 60,
      group = "RESILIENCE",
      defaultValue = "${1 * SECONDS * 1000}",
      min = 0L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int waitTimeAfterStart;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Wait Time After Session End (ms)",
      description = "Time to wait before advancing to a new LogMiner session once a LogMiner session has been ended.",
      displayPosition = 70,
      group = "RESILIENCE",
      defaultValue = "${1 * SECONDS * 1000}",
      min = 0L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int waitTimeAfterEnd;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Orphan Operations Event Scan Interval (ms)",
      description = "Time to wait between successive changes scans when orphan operations are identified. An orphan operation is one having either v$logmnr_contenst.xidsqn (transaction ID sequence number of the transaction that generated the change equal to 4294967295, or v$logmnr_contenst.xid (raw representation of the transaction identifier)  ending with FFFFFFFF.",
      displayPosition = 80,
      group = "RESILIENCE",
      defaultValue = "${2 * SECONDS * 1000}",
      min = 1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int orphanOperationsEventScanInterval;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Orphan Operations Event Scan Tries",
      description = "Number of times changes scans when orphan operations are identified will be tried.",
      displayPosition = 90,
      group = "RESILIENCE",
      defaultValue = "2",
      min = 0L,
      max = 2147483647L
   )
   public int orphanOperationsScanRetries;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Minimum Lag from Database Time (sec)",
      description = "Operations not older than defined lag will not be processed until distance between operation time and current database time is greater than it.",
      displayPosition = 100,
      group = "RESILIENCE",
      defaultValue = "${1 * SECONDS}",
      min = 0L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int minimumDatabaseLag;

   public List init(Stage.Context context, OracleCDCOriginConfigurationBean configuration) {
      return new ArrayList();
   }
}
