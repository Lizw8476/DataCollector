package com.streamsets.pipeline.lib.dirspooler.filesystem;

public class SpoolDirRunnableContext {
   private volatile boolean shouldSendNoMoreData;
   private volatile long noMoreDataRecordCount;
   private volatile long noMoreDataErrorCount;
   private volatile long noMoreDataFileCount;

   public boolean shouldSendNoMoreData() {
      return this.shouldSendNoMoreData;
   }

   public SpoolDirRunnableContext setShouldSendNoMoreData(boolean shouldSendNoMoreData) {
      this.shouldSendNoMoreData = shouldSendNoMoreData;
      return this;
   }

   public long getNoMoreDataRecordCount() {
      return this.noMoreDataRecordCount;
   }

   public SpoolDirRunnableContext setNoMoreDataRecordCount(long noMoreDataRecordCount) {
      this.noMoreDataRecordCount = noMoreDataRecordCount;
      return this;
   }

   public void addToNoMoreDataRecordCount(long value) {
      this.noMoreDataRecordCount += value;
   }

   public long getNoMoreDataErrorCount() {
      return this.noMoreDataErrorCount;
   }

   public SpoolDirRunnableContext setNoMoreDataErrorCount(long noMoreDataErrorCount) {
      this.noMoreDataErrorCount = noMoreDataErrorCount;
      return this;
   }

   public void addToNoMoreDataErrorCount(long value) {
      this.noMoreDataErrorCount += value;
   }

   public long getNoMoreDataFileCount() {
      return this.noMoreDataFileCount;
   }

   public SpoolDirRunnableContext setNoMoreDataFileCount(long noMoreDataFileCount) {
      this.noMoreDataFileCount = noMoreDataFileCount;
      return this;
   }

   public void addToNoMoreDataFileCount(long value) {
      this.noMoreDataFileCount += value;
   }

   public void resetCounters() {
      this.noMoreDataRecordCount = 0L;
      this.noMoreDataErrorCount = 0L;
      this.noMoreDataFileCount = 0L;
   }
}
