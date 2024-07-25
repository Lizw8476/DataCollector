package com.streamsets.pipeline.stage.destination.hive.queryexecutor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.lib.hive.HiveConfigBean;
import java.util.List;

public class HiveQueryExecutorConfig {
   @ConfigDefBean
   public HiveConfigBean hiveConfigBean;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "SQL Queries",
      description = "Queries that will be executed on Hive or Impala.",
      defaultValue = "",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "QUERY",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class}
   )
   public List queries;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve the date time of a time-based partition prefix",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "QUERY"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Stop On Query Failure",
      description = "Determines whether to stop executing the subsequent queries if there is a failure per record",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "QUERY",
      defaultValue = "true"
   )
   public boolean stopOnQueryFailure = true;

   public void init(Stage.Context context, String prefix, List issues) {
      this.hiveConfigBean.init(context, prefix, issues);
   }

   public void destroy() {
      this.hiveConfigBean.destroy();
   }
}
