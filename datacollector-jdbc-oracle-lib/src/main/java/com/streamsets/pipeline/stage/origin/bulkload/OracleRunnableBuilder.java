package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.PushSource;
import com.zaxxer.hikari.HikariDataSource;

public class OracleRunnableBuilder {
   protected PushSource.Context context;
   protected int batchSize;
   protected int batchesPerRequest;
   protected boolean stopThePipelineOnError;
   protected boolean useIsolationLevels;
   protected HikariDataSource dataSource;
   protected EventHandler eventHandler;
   protected Task task;

   OracleRunnableBuilder() {
   }

   OracleRunnableBuilder context(PushSource.Context context) {
      this.context = context;
      return this;
   }

   OracleRunnableBuilder batchSize(int batchSize) {
      this.batchSize = batchSize;
      return this;
   }

   OracleRunnableBuilder dataSource(HikariDataSource dataSource) {
      this.dataSource = dataSource;
      return this;
   }

   OracleRunnableBuilder useIsolationLevels(boolean useIsolationLevels) {
      this.useIsolationLevels = useIsolationLevels;
      return this;
   }

   OracleRunnableBuilder batchesPerRequest(int batchesPerRequest) {
      this.batchesPerRequest = batchesPerRequest;
      return this;
   }

   OracleRunnableBuilder stopThePipelineOnError(boolean stopThePipelineOnError) {
      this.stopThePipelineOnError = stopThePipelineOnError;
      return this;
   }

   OracleRunnableBuilder eventHandler(EventHandler eventHandler) {
      this.eventHandler = eventHandler;
      return this;
   }

   OracleRunnableBuilder task(Task task) {
      this.task = task;
      return this;
   }

   OracleRunnable build() {
      return new OracleRunnable(this);
   }
}
