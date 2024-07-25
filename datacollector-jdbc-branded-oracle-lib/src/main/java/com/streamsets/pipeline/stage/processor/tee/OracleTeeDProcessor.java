package com.streamsets.pipeline.stage.processor.tee;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.jdbc.JdbcTeeProcessorConfigBean;
import com.streamsets.pipeline.stage.config.OracleBrandedGroups;
import com.streamsets.pipeline.stage.config.OracleHikariPoolConfigBean;
import com.streamsets.pipeline.stage.processor.jdbctee.JdbcTeeProcessor;

@ConfigGroups(OracleBrandedGroups.class)
@GenerateResourceBundle
@HideConfigs({"hikariConfigBean.readOnly"})
public class OracleTeeDProcessor extends DProcessor {
   @ConfigDefBean
   public OracleHikariPoolConfigBean hikariConfigBean;
   @ConfigDefBean
   public JdbcTeeProcessorConfigBean jdbcTeeProcessorConfigBean;

   protected OracleHikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }

   protected Processor createProcessor() {
      return new JdbcTeeProcessor(this.jdbcTeeProcessorConfigBean.schema, this.jdbcTeeProcessorConfigBean.tableNameTemplate, this.jdbcTeeProcessorConfigBean.customMappings, this.jdbcTeeProcessorConfigBean.generatedColumnMappings, this.jdbcTeeProcessorConfigBean.encloseTableName, this.jdbcTeeProcessorConfigBean.rollbackOnError, this.jdbcTeeProcessorConfigBean.useMultiRowOp, this.jdbcTeeProcessorConfigBean.maxPrepStmtParameters, this.jdbcTeeProcessorConfigBean.changeLogFormat, this.getHikariConfigBean(), this.jdbcTeeProcessorConfigBean.defaultOperation, this.jdbcTeeProcessorConfigBean.unsupportedAction);
   }
}
