package com.streamsets.datacollector.execution.snapshot.common;

import com.streamsets.datacollector.runner.StageOutput;

import java.util.List;

public class SnapshotData {
   private final List<List<StageOutput>> snapshotBatches;

   public SnapshotData(List<List<StageOutput>> snapshotBatches) {
      this.snapshotBatches = snapshotBatches;
   }

   public List<List<StageOutput>> getSnapshotBatches() {
      return this.snapshotBatches;
   }
}
