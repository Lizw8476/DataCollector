package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.cache.CacheLoader;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;
import java.util.Map;

public class JdbcRunnableBuilder {
   protected PushSource.Context context;
   protected int threadNumber;
   protected int batchSize;
   protected TableJdbcConfigBean tableJdbcConfigBean;
   protected CommonSourceConfigBean commonSourceConfigBean;
   protected Map offsets;
   protected ConnectionManager connectionManager;
   protected MultithreadedTableProvider tableProvider;
   protected CacheLoader tableReadContextCache;
   protected RateLimiter queryRateLimiter;
   protected boolean isReconnect;
   protected Map infoMap;

   public JdbcRunnableBuilder context(PushSource.Context context) {
      this.context = context;
      return this;
   }

   public JdbcRunnableBuilder threadNumber(int threadNumber) {
      this.threadNumber = threadNumber;
      return this;
   }

   public JdbcRunnableBuilder batchSize(int batchSize) {
      this.batchSize = batchSize;
      return this;
   }

   public JdbcRunnableBuilder offsets(Map offsets) {
      this.offsets = offsets;
      return this;
   }

   public JdbcRunnableBuilder tableProvider(MultithreadedTableProvider tableProvider) {
      this.tableProvider = tableProvider;
      return this;
   }

   public JdbcRunnableBuilder connectionManager(ConnectionManager connectionManager) {
      this.connectionManager = connectionManager;
      return this;
   }

   public JdbcRunnableBuilder tableJdbcConfigBean(TableJdbcConfigBean tableJdbcConfigBean) {
      this.tableJdbcConfigBean = tableJdbcConfigBean;
      return this;
   }

   public JdbcRunnableBuilder commonSourceConfigBean(CommonSourceConfigBean commonSourceConfigBean) {
      this.commonSourceConfigBean = commonSourceConfigBean;
      return this;
   }

   public JdbcRunnableBuilder tableReadContextCache(CacheLoader tableReadContextCache) {
      this.tableReadContextCache = tableReadContextCache;
      return this;
   }

   public JdbcRunnableBuilder queryRateLimiter(RateLimiter queryRateLimiter) {
      this.queryRateLimiter = queryRateLimiter;
      return this;
   }

   public JdbcRunnableBuilder isReconnect(boolean isReconnect) {
      this.isReconnect = isReconnect;
      return this;
   }

   public JdbcRunnableBuilder sourceTableInfo(Map infoMap) {
      this.infoMap = infoMap;
      return this;
   }

   public JdbcBaseRunnable build() {
      return new TableJdbcRunnable(this.context, this.threadNumber, this.batchSize, this.offsets, this.tableProvider, this.connectionManager, this.tableJdbcConfigBean, this.commonSourceConfigBean, this.tableReadContextCache, this.queryRateLimiter);
   }
}
