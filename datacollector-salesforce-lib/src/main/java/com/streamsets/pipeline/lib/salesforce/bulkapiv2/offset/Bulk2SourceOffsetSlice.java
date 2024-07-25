package com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import java.util.concurrent.CompletableFuture;

public class Bulk2SourceOffsetSlice {
   @JsonIncluded
   private int initialPosition;
   @JsonIncluded
   private int finalPosition;
   @JsonIncluded
   private String initialOffset;
   @JsonIncluded
   private String finalOffset;
   @JsonIncluded
   private String commitOffset;
   @JsonIncluded
   private boolean done = false;
   public String threadName;
   private CompletableFuture future;
   public int threadSize;
   public int batchSize;
   public String currentOffset;
   public String[] headers;
   public String[] fields;

   public int getInitialPosition() {
      return this.initialPosition;
   }

   public boolean isComplete() {
      return this.getCommitOffset() != null && this.getCommitOffset().equals(this.getFinalOffset());
   }

   public Bulk2SourceOffsetSlice setInitialPosition(int initialPosition) {
      this.initialPosition = initialPosition;
      return this;
   }

   public int getFinalPosition() {
      return this.finalPosition;
   }

   public Bulk2SourceOffsetSlice setFinalPosition(int finalPosition) {
      this.finalPosition = finalPosition;
      return this;
   }

   public String getInitialOffset() {
      return this.initialOffset;
   }

   public Bulk2SourceOffsetSlice setInitialOffset(String initialOffset) {
      this.initialOffset = initialOffset;
      return this;
   }

   public String getFinalOffset() {
      return this.finalOffset;
   }

   public Bulk2SourceOffsetSlice setFinalOffset(String finalOffset) {
      this.finalOffset = finalOffset;
      return this;
   }

   public String getCommitOffset() {
      return this.commitOffset;
   }

   public Bulk2SourceOffsetSlice setCommitOffset(String commitOffset) {
      this.commitOffset = commitOffset;
      return this;
   }

   public boolean isDone() {
      return this.done;
   }

   public Bulk2SourceOffsetSlice setDone(boolean done) {
      this.done = done;
      return this;
   }

   public CompletableFuture getFuture() {
      return this.future;
   }

   public Bulk2SourceOffsetSlice setFuture(CompletableFuture future) {
      this.future = future;
      return this;
   }

   public String toString() {
      return "initialPosition" + '=' + '\'' + this.initialPosition + '\'' + " - " + "finalPosition" + '=' + '\'' + this.finalPosition + '\'' + " - " + "initialOffset" + '=' + '\'' + this.initialOffset + '\'' + " - " + "finalOffset" + '=' + '\'' + this.finalOffset + '\'' + " - " + "commitOffset" + '=' + '\'' + this.commitOffset + '\'' + " - " + "done" + '=' + '\'' + this.done + '\'';
   }

   public String extendedString() {
      return "threadSize" + '=' + '\'' + this.threadSize + '\'' + " - " + "batchSize" + '=' + '\'' + this.batchSize + '\'' + " - " + "currentOffset" + '=' + '\'' + this.currentOffset + '\'' + " - " + "headers" + '=' + '\'' + (this.headers == null ? "<empty>" : this.headers.length) + '\'' + " - " + "fields" + '=' + '\'' + (this.fields == null ? "<empty>" : this.fields.length) + '\'';
   }
}
