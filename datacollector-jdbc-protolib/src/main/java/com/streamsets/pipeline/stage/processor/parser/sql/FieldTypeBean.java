package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class FieldTypeBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      displayPosition = 10,
      group = "PARSE"
   )
   public String name;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "JDBC Type",
      displayPosition = 20,
      group = "JDBC"
   )
   @ValueChooserModel(JDBCTypeChooserValues.class)
   public JDBCTypes type;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Precision",
      displayPosition = 20,
      dependsOn = "type",
      triggeredByValue = {"NUMERIC", "DECIMAL"},
      group = "JDBC"
   )
   public int precision;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Scale",
      displayPosition = 20,
      dependsOn = "type",
      triggeredByValue = {"NUMERIC", "DECIMAL"},
      group = "JDBC"
   )
   public int scale;
}
