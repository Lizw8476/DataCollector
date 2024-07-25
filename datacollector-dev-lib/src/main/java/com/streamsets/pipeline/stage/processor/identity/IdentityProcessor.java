package com.streamsets.pipeline.stage.processor.identity;

import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Dev Identity",
   description = "It echoes every record it receives without changing, other than stage header information",
   icon = "dev.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EMR_BATCH, ExecutionMode.EDGE},
   upgraderDef = "upgrader/IdentityProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht"
)
public class IdentityProcessor extends SingleLaneRecordProcessor {
   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      batchMaker.addRecord(record);
   }
}
