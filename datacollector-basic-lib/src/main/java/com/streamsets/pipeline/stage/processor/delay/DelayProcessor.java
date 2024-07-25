package com.streamsets.pipeline.stage.processor.delay;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.util.Iterator;

@GenerateResourceBundle
@StageDef(
   version = 2,
   label = "Delay",
   description = "Allows you to delay any records passing through it by a given number of milliseconds",
   icon = "delay.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   flags = {StageBehaviorFlags.PASSTHROUGH},
   upgraderDef = "upgrader/DelayProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_jh5_qxf_wbb"
)
public class DelayProcessor extends SingleLaneRecordProcessor {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Delay Between Batches",
      description = "Milliseconds to wait before sending records to next stage",
      displayMode = DisplayMode.BASIC,
      min = 0L,
      max = 2147483647L
   )
   public int delay;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Skip Delay on Empty Batch",
      description = "Skips the configured delay for empty batches",
      displayMode = DisplayMode.BASIC
   )
   public boolean skipDelayOnEmptyBatch;

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Iterator records = batch.getRecords();
      if (this.delay > 0 && (records.hasNext() || !this.skipDelayOnEmptyBatch)) {
         ThreadUtil.sleep((long)this.delay);
      }

      while(records.hasNext()) {
         this.process((Record)records.next(), batchMaker);
      }

   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      batchMaker.addRecord(record);
   }
}
