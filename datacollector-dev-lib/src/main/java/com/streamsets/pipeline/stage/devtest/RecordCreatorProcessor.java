package com.streamsets.pipeline.stage.devtest;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import java.util.Iterator;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Dev Record Creator",
   description = "It creates 2 records from each original record",
   icon = "dev.png",
   upgraderDef = "upgrader/RecordCreatorProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht"
)
public class RecordCreatorProcessor extends SingleLaneProcessor {
   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         Record record1 = ((Processor.Context)this.getContext()).cloneRecord(record, "clone_1");
         Record record2 = ((Processor.Context)this.getContext()).cloneRecord(record, "clone_2");
         record1.getHeader().setAttribute("expanded", "1");
         record2.getHeader().setAttribute("expanded", "2");
         batchMaker.addRecord(record1);
         batchMaker.addRecord(record2);
      }

   }
}
