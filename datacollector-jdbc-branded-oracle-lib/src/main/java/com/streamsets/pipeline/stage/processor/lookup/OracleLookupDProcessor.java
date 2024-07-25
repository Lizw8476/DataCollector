package com.streamsets.pipeline.stage.processor.lookup;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.jdbc.JdbcLookupProcessorConfigBean;
import com.streamsets.pipeline.stage.config.OracleBrandedGroups;
import com.streamsets.pipeline.stage.config.OracleHikariPoolConfigBean;
import com.streamsets.pipeline.stage.processor.jdbclookup.JdbcLookupProcessor;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;

@ConfigGroups(OracleBrandedGroups.class)
@HideConfigs({"hikariConfigBean.readOnly"})
@GenerateResourceBundle
public class OracleLookupDProcessor extends DProcessor {
   @ConfigDefBean
   public OracleHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean(
      groups = {"JDBC"}
   )
   public CacheConfig cacheConfig = new CacheConfig();
   @ConfigDefBean
   public JdbcLookupProcessorConfigBean jdbcLookupProcessorConfigBean;

   protected OracleHikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Processor createProcessor() {
      return new JdbcLookupProcessor(this.jdbcLookupProcessorConfigBean.query, this.jdbcLookupProcessorConfigBean.validateColumnMappings, this.jdbcLookupProcessorConfigBean.columnMappings, this.jdbcLookupProcessorConfigBean.multipleValuesBehavior, this.jdbcLookupProcessorConfigBean.missingValuesBehavior, this.jdbcLookupProcessorConfigBean.unknownTypeAction, this.jdbcLookupProcessorConfigBean.maxClobSize, this.jdbcLookupProcessorConfigBean.maxBlobSize, this.getHikariConfigBean(), this.cacheConfig);
   }
}
