package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.List;

public class TableConfigBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Table or View Configuration",
      description = "Configuration defining the tables or views and rows to read from",
      displayPosition = 210,
      group = "TABLE_DEFINITION"
   )
   @ListBeanModel
   public List tablesInformation = new ArrayList();
}
