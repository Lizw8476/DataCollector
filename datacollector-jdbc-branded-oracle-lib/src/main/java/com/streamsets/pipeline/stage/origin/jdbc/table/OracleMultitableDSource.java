package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.stage.config.OracleBrandedGroups;
import com.streamsets.pipeline.stage.config.OracleHikariPoolConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;

@GenerateResourceBundle
@ConfigGroups(OracleBrandedGroups.class)
@HideConfigs({"commonSourceConfigBean.allowLateTable", "commonSourceConfigBean.enableSchemaChanges", "commonSourceConfigBean.txnWindow"})
public class OracleMultitableDSource extends DPushSource {
   @ConfigDefBean
   public OracleHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public TableJdbcConfigBean tableJdbcConfigBean;
   @ConfigDefBean
   public CommonSourceConfigBean commonSourceConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected TableJdbcConfigBean getTableJdbcConfigBean() {
      return this.tableJdbcConfigBean;
   }

   protected PushSource createPushSource() {
      return new TableJdbcSource(this.getHikariConfigBean(), this.commonSourceConfigBean, this.getTableJdbcConfigBean());
   }
}
