package com.streamsets.pipeline.stage.processor.jdbclookup;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcLookupProcessorConfigBean;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;

@StageDef(
   version = 7,
   label = "JDBC Lookup",
   description = "Lookup values via JDBC to enrich records.",
   icon = "rdbms.png",
   upgrader = JdbcLookupProcessorUpgrader.class,
   upgraderDef = "upgrader/JdbcLookupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kbr_2cy_hw",
   tags = {"JDBC", "SQL", "SQL Server", "MySQL", "MariaDB", "Oracle", "PostgreSQL", "Microsoft", "AWS", "Amazon", "Aurora"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class JdbcLookupDProcessor extends DProcessor {
   @ConfigDefBean
   public JdbcHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean(
      groups = {"JDBC"}
   )
   public CacheConfig cacheConfig = new CacheConfig();
   @ConfigDefBean
   public JdbcLookupProcessorConfigBean jdbcLookupProcessorConfigBean;

   protected HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Processor createProcessor() {
      return new JdbcLookupProcessor(this.jdbcLookupProcessorConfigBean.query, this.jdbcLookupProcessorConfigBean.validateColumnMappings, this.jdbcLookupProcessorConfigBean.columnMappings, this.jdbcLookupProcessorConfigBean.multipleValuesBehavior, this.jdbcLookupProcessorConfigBean.missingValuesBehavior, this.jdbcLookupProcessorConfigBean.unknownTypeAction, this.jdbcLookupProcessorConfigBean.maxClobSize, this.jdbcLookupProcessorConfigBean.maxBlobSize, this.getHikariConfigBean(), this.cacheConfig);
   }
}
