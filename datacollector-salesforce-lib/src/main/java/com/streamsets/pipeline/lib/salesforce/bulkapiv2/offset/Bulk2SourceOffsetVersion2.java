package com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;
import java.util.HashMap;
import java.util.Map;

@OffsetMetadata(
   version = "2",
   handler = Bulk2SourceOffsetHandlerVersion2.class
)
public class Bulk2SourceOffsetVersion2 extends Offset {
   @JsonIncluded
   private String initialOffset;
   @JsonIncluded
   private String finalOffset;
   @JsonIncluded
   private String commitOffset;
   @JsonIncluded
   private boolean done = false;
   @JsonIncluded
   private Map slices = new HashMap();

   public boolean isEmpty() {
      return this.initialOffset == null;
   }

   public boolean isComplete() {
      return this.getSlices() == null || this.getSlices().isEmpty() || this.getSlices().values().stream().allMatch(Bulk2SourceOffsetSlice::isComplete);
   }

   public void status() {
      this.getSlices().forEach((thread, slice) -> {
         this.setDone(slice.isComplete());
      });
      this.setDone(this.getSlices() == null || this.getSlices().isEmpty() || this.getSlices().values().stream().allMatch(Bulk2SourceOffsetSlice::isDone));
   }

   public String getInitialOffset() {
      return this.initialOffset;
   }

   public Bulk2SourceOffsetVersion2 setInitialOffset(String initialOffset) {
      this.initialOffset = initialOffset;
      return this;
   }

   public String getFinalOffset() {
      return this.finalOffset;
   }

   public Bulk2SourceOffsetVersion2 setFinalOffset(String finalOffset) {
      this.finalOffset = finalOffset;
      return this;
   }

   public String getCommitOffset() {
      return this.commitOffset;
   }

   public Bulk2SourceOffsetVersion2 setCommitOffset(String commitOffset) {
      this.commitOffset = commitOffset;
      return this;
   }

   public boolean isDone() {
      return this.done;
   }

   public Bulk2SourceOffsetVersion2 setDone(boolean done) {
      this.done = done;
      return this;
   }

   public Map getSlices() {
      return this.slices;
   }

   public Bulk2SourceOffsetVersion2 setSlices(Map slices) {
      this.slices = slices;
      return this;
   }

   public String toString() {
      return super.toString() + "initialOffset" + '=' + '\'' + this.initialOffset + '\'' + " - " + "finalOffset" + '=' + '\'' + this.finalOffset + '\'' + " - " + "commitOffset" + '=' + '\'' + this.commitOffset + '\'' + " - " + "done" + '=' + '\'' + this.done + '\'' + " - " + "slices" + '=' + '\'' + Joiner.on(" - ").withKeyValueSeparator('=').join(this.slices) + '\'';
   }
}
