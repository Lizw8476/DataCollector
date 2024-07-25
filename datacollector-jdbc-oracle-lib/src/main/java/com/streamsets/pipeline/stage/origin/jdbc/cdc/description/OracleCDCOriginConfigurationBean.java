package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import java.util.ArrayList;
import java.util.List;

public class OracleCDCOriginConfigurationBean {
   @ConfigDefBean(
      groups = {"CONNECTION", "DATA", "JDBC", "CREDENTIALS"}
   )
   public OracleCDCOriginHikariPoolConfigurationBean hikari = new OracleCDCOriginHikariPoolConfigurationBean();
   @ConfigDefBean(
      groups = {"ORACLE"}
   )
   public OracleCDCOriginOracleConfigurationBean oracle = new OracleCDCOriginOracleConfigurationBean();
   @ConfigDefBean(
      groups = {"DATA"}
   )
   public OracleCDCOriginDataConfigurationBean data;
   @ConfigDefBean(
      groups = {"RESILIENCE"}
   )
   public OracleCDCOriginResilienceConfigurationBean resilience = new OracleCDCOriginResilienceConfigurationBean();
   @ConfigDefBean(
      groups = {"TUNING"}
   )
   public OracleCDCOriginTuningConfigurationBean tuning = new OracleCDCOriginTuningConfigurationBean();
   public OracleCDCOriginWorkbenchConfigurationBean workbench = new OracleCDCOriginWorkbenchConfigurationBean();

   public List init(Stage.Context context) {
      List issues = new ArrayList();
      issues.addAll(this.hikari.init(context, this));
      issues.addAll(this.oracle.init(context, this));
      issues.addAll(this.data.init(context, this));
      issues.addAll(this.resilience.init(context, this));
      issues.addAll(this.tuning.init(context, this));
      issues.addAll(this.workbench.init(context, this));
      return issues;
   }
}
