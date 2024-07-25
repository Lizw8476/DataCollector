package com.streamsets.pipeline.stage.destination.bigtable;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class BigtableRowKeyMapping {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Field Path",
      description = "Field path in the incoming record to use when creating the row key.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String rowKeyComponent;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "",
      label = "Column Width",
      description = "If the field path's data type is a String, specify the desired number of characters to be used.  String data will be padded or truncated to this length. Other data types will use their default width.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public int columnWidth;
}
