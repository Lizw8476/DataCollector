package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.MathEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginSetting;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.FetchChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.FetchValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.LogMinerQueryStrategyChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.LogMinerQueryStrategyValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RingBufferWaitStrategyChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RingBufferWaitStrategyValues;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class OracleCDCOriginTuningConfigurationBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Fetch Strategy",
      description = "Strategy to apply when buffering LogMiner results before starting records processing for a given LogMiner window.",
      displayPosition = 10,
      group = "TUNING",
      defaultValue = "DIRECT"
   )
   @ValueChooserModel(FetchChooserValues.class)
   public FetchValues fetchStrategy;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Fetch Overflow",
      description = "When using fetch strategy Queue in Memory with Overflow on Disk, it indicates the maximum number of records to place in memory before overflowing to disk. Value -1 indicates never overflow; it is equivalent to strategy Queue in Memory. Value 0 indicates always overflow; it is equivalent to strategy Queue on Disk.",
      displayPosition = 20,
      group = "TUNING",
      defaultValue = "500000",
      min = -1L,
      max = 2147483647L,
      elDefs = {MathEL.class},
      dependsOn = "fetchStrategy",
      triggeredByValue = {"MEMORY_OVERFLOW_DISK"}
   )
   public int fetchOverflow;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Max Batch Size (records)",
      description = "Maximum number of records in a batch.",
      displayPosition = 30,
      group = "TUNING",
      defaultValue = "1000",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Max Batch Vault Size (batches)",
      description = "Maximum number of pre-generated batches. It must be a power of 2. Keep it small if you have memory constraints or if your pipeline is significantly slower than this origin.",
      displayPosition = 40,
      group = "TUNING",
      defaultValue = "64",
      min = 1L,
      max = 524288L
   )
   public int maxBatchVaultSize;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Max Batch Wait Time (ms)",
      description = "Maximum time to wait to fill a batch before sending it. If it's set to -1, it will wait until the batch is full (based on the Max Batch Size configuration) or until Max Wait Time expires. Multiply by 1000 if using ELs (eg.: ${1 * MINUTES * 1000}).",
      displayPosition = 50,
      group = "TUNING",
      defaultValue = "${5 * SECONDS * 1000}",
      min = -1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int maxBatchWaitTime;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Archived Logs Availability Check Frequency (ms)",
      description = "Frequency with which, in standby databases, checks are made for available archived redo logs. Multiply by 1000 if using ELs (eg.: ${1 * MINUTES * 1000}).",
      displayPosition = 60,
      group = "TUNING",
      defaultValue = "${5 * SECONDS * 1000}",
      dependsOn = "^configuration.oracle.databaseRole",
      triggeredByValue = {"STANDBY"},
      min = 1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int availableArchivedLogsCheckFrequency;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Eviction Check Frequency (ms)",
      description = "Frequency with which transactions are checked for eviction. Multiply by 1000 if using ELs (eg.: ${1 * MINUTES * 1000}).",
      displayPosition = 70,
      group = "TUNING",
      defaultValue = "${1 * MINUTES * 1000}",
      min = 1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int evictionCheckFrequency;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Buffer Size",
      description = "Size of the internal buffers queues. It must be a power of 2.",
      displayPosition = 80,
      group = "TUNING",
      defaultValue = "8192",
      min = 1L,
      max = 524288L
   )
   public int ringBufferSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Buffer Wait Strategy",
      description = "Determines how to wait for events to be placed into the buffer.",
      displayPosition = 90,
      group = "TUNING",
      defaultValue = "BLOCKING"
   )
   @ValueChooserModel(RingBufferWaitStrategyChooserValues.class)
   public RingBufferWaitStrategyValues ringBufferWaitStrategy;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "LogMiner Contents Query Strategy",
      description = "Column to use when scanning LogMiner contents to select filtered operations.",
      displayPosition = 100,
      group = "TUNING",
      defaultValue = "OBJECT"
   )
   @ValueChooserModel(LogMinerQueryStrategyChooserValues.class)
   public LogMinerQueryStrategyValues queryStrategy;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Query Fetch Size",
      description = "Fetching all the rows for one query might require several hits to the database. This value controls how many hits will be necessary. To improve performance, set it as large as possible; this will imply larger memory usage.",
      displayPosition = 110,
      group = "TUNING",
      defaultValue = "20000",
      min = 1L,
      max = 2147483647L
   )
   public int fetchSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Query Timeout (ms)",
      description = "Maximum time to wait for a query to finish. Use 0 for no limit. Multiply by 1000 if using ELs (eg.: ${1 * MINUTES * 1000}).",
      displayPosition = 120,
      group = "TUNING",
      defaultValue = "${10 * MINUTES * 1000}",
      min = 0L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int queryTimeout;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "SQL Parser Threads",
      description = "Number of threads for parallel SQL parse. Set 0 to use as many threads as available processors.",
      displayPosition = 130,
      group = "TUNING",
      defaultValue = "32",
      dependsOn = "^configuration.data.parseRedo",
      triggeredByValue = {"True"},
      min = 0L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int parserThreads;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Summary Update Frequency (ms)",
      description = "Frequency with which UI summary is updated. Large values can produce unresponsive pipelines. Multiply by 1000 if using ELs (eg.: ${1 * MINUTES * 1000}).",
      displayPosition = 140,
      group = "TUNING",
      defaultValue = "${1 * SECONDS * 1000}",
      min = 1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int summaryUpdateFrequency;
   public int queryTimeoutSeconds;

   public List init(Stage.Context context, OracleCDCOriginConfigurationBean configuration) {
      this.queryTimeoutSeconds = (int)TimeUnit.MILLISECONDS.toSeconds((long)this.queryTimeout);
      List issues = new ArrayList();
      if (this.maxBatchWaitTime == 0) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.TUNING.getLabel(), OracleCDCOriginSetting.MAX_BATCH_WAIT_TIME.getLabel(), OracleCDCOriginError.ORACLE_CDC_0027, new Object[0]));
      }

      if ((this.maxBatchVaultSize & this.maxBatchVaultSize - 1) != 0) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.TUNING.getLabel(), OracleCDCOriginSetting.MAX_BATCH_VAULT_SIZE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0078, new Object[0]));
      }

      if ((this.ringBufferSize & this.ringBufferSize - 1) != 0) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.TUNING.getLabel(), OracleCDCOriginSetting.RING_BUFFER_SIZE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0009, new Object[0]));
      }

      return issues;
   }
}
