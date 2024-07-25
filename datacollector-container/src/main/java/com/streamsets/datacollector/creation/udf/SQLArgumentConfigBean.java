package com.streamsets.datacollector.creation.udf;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SQLArgumentConfigBean {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Argument Type",
      displayPosition = 30,
      group = "ADVANCED",
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(SQLArgumentTypeChooserValues.class)
   public SQLType argumentType;
}
