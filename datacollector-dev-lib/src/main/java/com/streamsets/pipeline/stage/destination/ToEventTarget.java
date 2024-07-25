package com.streamsets.pipeline.stage.destination;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "To Event",
   description = "It echoes root field from records as a body of an event. For development purpose only.",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   icon = "dev.png",
   producesEvents = true,
   upgraderDef = "upgrader/ToEventTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht"
)
public class ToEventTarget extends BaseTarget {
   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();
      int counter = 1;

      while(it.hasNext()) {
         String recordSourceId = Utils.format("event:{}:{}:{}", new Object[]{"event-target", 1, counter++});
         EventRecord event = ((Target.Context)this.getContext()).createEventRecord("event-target", 1, recordSourceId);
         event.set(((Record)it.next()).get());
         ((Target.Context)this.getContext()).toEvent(event);
      }

   }
}
