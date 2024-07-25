package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;

public class OracleBulkHikariPoolConfigBean extends JdbcHikariPoolConfigBean {
   public int getMaximumPoolSize() {
      return this.maximumPoolSize + 1;
   }
}
