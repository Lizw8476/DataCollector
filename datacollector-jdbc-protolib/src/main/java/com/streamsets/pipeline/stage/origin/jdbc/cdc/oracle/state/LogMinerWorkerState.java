package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerResultSetWrapper;

public class LogMinerWorkerState {
   private volatile boolean error;
   private volatile boolean generationStarted = false;
   private volatile boolean shutdownRequested = false;
   private volatile long lastFetchTime;
   private volatile boolean flushing = false;
   private volatile LogMinerResultSetWrapper resultSet = null;

   public boolean isError() {
      return this.error;
   }

   public LogMinerWorkerState setError(boolean error) {
      this.error = error;
      return this;
   }

   public boolean isGenerationStarted() {
      return this.generationStarted;
   }

   public LogMinerWorkerState setGenerationStarted(boolean generationStarted) {
      this.generationStarted = generationStarted;
      return this;
   }

   public boolean isShutdownRequested() {
      return this.shutdownRequested;
   }

   public LogMinerWorkerState setShutdownRequested(boolean shutdownRequested) {
      this.shutdownRequested = shutdownRequested;
      return this;
   }

   public long getLastFetchTime() {
      return this.lastFetchTime;
   }

   public LogMinerWorkerState setLastFetchTime(long lastFetchTime) {
      this.lastFetchTime = lastFetchTime;
      return this;
   }

   public boolean isFlushing() {
      return this.flushing;
   }

   public LogMinerWorkerState setFlushing(boolean flushing) {
      this.flushing = flushing;
      return this;
   }

   public LogMinerResultSetWrapper getResultSet() {
      return this.resultSet;
   }

   public LogMinerWorkerState setResultSet(LogMinerResultSetWrapper resultSet) {
      this.resultSet = resultSet;
      return this;
   }
}
