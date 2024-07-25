package com.streamsets.pipeline.lib.jdbc.multithread;

public class SQLServerCDCRunnableBuilder extends JdbcRunnableBuilder {
   public JdbcBaseRunnable build() {
      return new CDCJdbcRunnable(this.context, this.threadNumber, this.batchSize, this.offsets, this.tableProvider, this.connectionManager, this.tableJdbcConfigBean, this.commonSourceConfigBean, this.tableReadContextCache, this.queryRateLimiter, this.isReconnect, this.infoMap);
   }
}
