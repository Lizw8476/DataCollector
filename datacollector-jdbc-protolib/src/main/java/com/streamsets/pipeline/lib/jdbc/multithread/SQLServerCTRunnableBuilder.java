package com.streamsets.pipeline.lib.jdbc.multithread;

public class SQLServerCTRunnableBuilder extends JdbcRunnableBuilder {
   public JdbcBaseRunnable build() {
      return new CTJdbcRunnable(this.context, this.threadNumber, this.batchSize, this.offsets, this.tableProvider, this.connectionManager, this.tableJdbcConfigBean, this.commonSourceConfigBean, this.tableReadContextCache, this.queryRateLimiter);
   }
}
