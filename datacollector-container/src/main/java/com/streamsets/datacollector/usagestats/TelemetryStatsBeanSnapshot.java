package com.streamsets.datacollector.usagestats;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class TelemetryStatsBeanSnapshot extends AbstractStatsBeanSnapshot {
   protected void incrementStageMilliseconds(Map newStageMilliseconds) {
      Iterator var2 = newStageMilliseconds.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         if (this.snapshot.getStageMilliseconds().containsKey(entry.getKey())) {
            Long newVal = (Long)this.snapshot.getStageMilliseconds().get(entry.getKey()) + (Long)entry.getValue();
            this.snapshot.getStageMilliseconds().put((String)entry.getKey(), newVal);
         } else {
            this.snapshot.getStageMilliseconds().put((String)entry.getKey(), (Long)entry.getValue());
         }
      }

   }

   protected void incrementErrorCodes(Map newErrorCodes) {
      Iterator var2 = newErrorCodes.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         if (this.snapshot.getErrorCodes().containsKey(entry.getKey())) {
            Long newVal = (Long)this.snapshot.getErrorCodes().get(entry.getKey()) + (Long)entry.getValue();
            this.snapshot.getErrorCodes().put((String)entry.getKey(), newVal);
         } else {
            this.snapshot.getErrorCodes().put((String)entry.getKey(), (Long)entry.getValue());
         }
      }

   }

   protected void incrementCreateToPreview(List newCreateToPreview) {
      Iterator var2 = newCreateToPreview.iterator();

      while(var2.hasNext()) {
         FirstPipelineUse firstPipelineUse = (FirstPipelineUse)var2.next();
         if (!this.snapshot.getCreateToPreview().contains(firstPipelineUse)) {
            this.snapshot.getCreateToPreview().add(firstPipelineUse);
         }
      }

   }

   protected void incrementCreateToRun(List newCreateToRun) {
      Iterator var2 = newCreateToRun.iterator();

      while(var2.hasNext()) {
         FirstPipelineUse firstPipelineUse = (FirstPipelineUse)var2.next();
         if (!this.snapshot.getCreateToRun().contains(firstPipelineUse)) {
            this.snapshot.getCreateToRun().add(firstPipelineUse);
         }
      }

   }
}
