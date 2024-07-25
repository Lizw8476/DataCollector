package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

import com.streamsets.pipeline.api.Label;

public enum WorkerType implements Label {
   DELVER("Delver"),
   READER("Reader"),
   MERGER("Merger"),
   WRITER("Writer"),
   SENDER("Sender");

   private final String label;

   private WorkerType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WorkerType[] $values() {
      return new WorkerType[]{DELVER, READER, MERGER, WRITER, SENDER};
   }
}
