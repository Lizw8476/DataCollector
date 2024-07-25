package com.streamsets.pipeline.stage.destination.singlestore;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcTargetConfigBean;
import com.streamsets.pipeline.stage.config.SingleStoreConfigBean;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "SingleStore",
   description = "Insert, update, delete and load data to a SingleStore destination",
   upgraderDef = "upgrader/SingleStoreDTarget.yaml",
   icon = "singlestore.png",
   onlineHelpRefUrl = "index.html?contextID=task_xvw_xjj_twb"
)
@ConfigGroups(SingleStoreGroups.class)
@HideConfigs({"hikariConfigBean.autoCommit", "hikariConfigBean.connectionTestQuery", "hikariConfigBean.driverClassName", "hikariConfigBean.readOnly", "jdbcTargetConfigBean.encloseTableName", "jdbcTargetConfigBean.maxPrepStmtParameters", "jdbcTargetConfigBean.rollbackOnError", "jdbcTargetConfigBean.useMultiRowInsert"})
public class SingleStoreDTarget extends DTarget {
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcTargetConfigBean jdbcTargetConfigBean;
   @ConfigDefBean
   public SingleStoreConfigBean singleStoreConfigBean;

   protected Target createTarget() {
      return new SingleStoreTarget(this.hikariConfigBean, this.jdbcTargetConfigBean, this.singleStoreConfigBean);
   }
}
