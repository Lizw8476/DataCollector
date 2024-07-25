package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcSourceConfigBean;
import com.streamsets.pipeline.stage.config.OracleBrandedGroups;
import com.streamsets.pipeline.stage.config.OracleHikariPoolConfigBean;

@GenerateResourceBundle
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.queriesPerSecond", "commonSourceConfigBean.txnWindow", "jdbcSourceConfigBean.txnIdColumnName", "jdbcSourceConfigBean.txnMaxSize"})
@ConfigGroups(OracleBrandedGroups.class)
public class OracleDSource extends DSource {
   @ConfigDefBean
   public OracleHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean;
   @ConfigDefBean
   public JdbcSourceConfigBean jdbcSourceConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Source createSource() {
      return new JdbcSource(this.jdbcSourceConfigBean.isIncrementalMode, this.jdbcSourceConfigBean.query, this.jdbcSourceConfigBean.initialOffset, this.jdbcSourceConfigBean.offsetColumn, this.jdbcSourceConfigBean.disableValidation, "", 0, this.jdbcSourceConfigBean.jdbcRecordType, this.commonSourceConfigBean, this.jdbcSourceConfigBean.createJDBCNsHeaders, this.jdbcSourceConfigBean.jdbcNsHeaderPrefix, this.getHikariConfigBean(), this.jdbcSourceConfigBean.unknownTypeAction, this.jdbcSourceConfigBean.queryInterval);
   }
}
