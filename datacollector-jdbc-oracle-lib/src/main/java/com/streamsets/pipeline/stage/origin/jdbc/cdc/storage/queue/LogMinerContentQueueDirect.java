package com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementFetchResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.io.IOException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Optional;

public class LogMinerContentQueueDirect implements LogMinerContentQueue {
   private final Optional currentStartChange;
   private final Optional currentStopChange;
   private int records = 0;
   private LogMinerContent last = null;
   private long fetchedRows = 0L;
   private long obtainedRows = 0L;
   private StatementFetchResult fetchResult;
   private Iterator fetchIterator;

   public LogMinerContentQueueDirect(Optional currentStartChange, Optional currentStopChange) {
      this.currentStartChange = currentStartChange;
      this.currentStopChange = currentStopChange;
   }

   public void fetch(StatementFetchResult fetchResult) {
      this.fetchResult = fetchResult;
      this.fetchIterator = fetchResult.getResult().iterator();
   }

   public boolean offer(LogMinerContent logMinerContent) {
      ++this.fetchedRows;
      return true;
   }

   public LogMinerContent poll() {
      LogMinerContent logMinerContent = null;

      try {
         logMinerContent = (LogMinerContent)this.fetchIterator.next();
         ++this.obtainedRows;
      } catch (IllegalStateException | NoSuchElementException var3) {
         logMinerContent = null;
      }

      return logMinerContent;
   }

   public void close() throws IOException {
      if (this.fetchedRows != this.obtainedRows) {
         LogVault.trace("Obtained more records than fetched: <{} - {}> - <{} - {}>", this.fetchedRows, this.obtainedRows, this.currentStartChange.get(), this.currentStopChange.get());
      }

      try {
         if (this.fetchResult != null && this.fetchResult.getHandle() != null) {
            this.fetchResult.getHandle().close();
         } else {
            LogVault.trace("Fetch result is null. No need to close handle...");
         }
      } catch (Exception var3) {
         LogVault.trace((String)"Couldn't close handle {}. You can ignore this message. Handle will self-close automatically.", (Object)(this.fetchResult.getHandle() == null ? "<null>" : this.fetchResult.getHandle().toString()));
      }

      try {
         if (this.fetchResult != null) {
            this.fetchResult.close();
         } else {
            LogVault.trace("Fetch result is null. No need to close it...");
         }
      } catch (Exception var2) {
         LogVault.trace((String)"Couldn't close fetch result {}. You can ignore this message. Fetch result will self-close automatically.", (Object)(this.fetchResult.getHandle() == null ? "<null>" : this.fetchResult.getHandle().toString()));
      }

      this.fetchResult = null;
   }

   public int top() {
      return this.records;
   }

   public LogMinerContent getLast() {
      return this.last;
   }

   public void setLast(LogMinerContent last) {
      this.last = last;
   }
}
