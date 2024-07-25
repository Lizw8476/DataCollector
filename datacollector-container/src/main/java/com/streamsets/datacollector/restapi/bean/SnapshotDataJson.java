package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.datacollector.execution.snapshot.common.SnapshotData;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class SnapshotDataJson {
   private final SnapshotData snapshotData;

   public SnapshotDataJson(List<List<StageOutputJson>> snapshotJson) {
      List<List<StageOutput>> result = new ArrayList<>(snapshotJson.size());
      for(List<StageOutputJson> snapshot : snapshotJson) {
         result.add(BeanHelper.unwrapStageOutput(snapshot));
      }

      this.snapshotData = new SnapshotData(result);
   }

   public SnapshotDataJson(SnapshotData snapshotData) {
      Utils.checkNotNull(snapshotData, "snapshotData");
      this.snapshotData = snapshotData;
   }

   public List<List<StageOutputJson>> getSnapshotBatches() {
      List<List<StageOutputJson>> result = new ArrayList<>(snapshotData.getSnapshotBatches().size());
      for(List<StageOutput> snapshot : snapshotData.getSnapshotBatches()) {
         result.add(BeanHelper.wrapStageOutput(snapshot));
      }
      return result;
   }

   @JsonIgnore
   public SnapshotData getSnapshotData() {
      return this.snapshotData;
   }
}
