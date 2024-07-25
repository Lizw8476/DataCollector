package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MissingValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehaviorChooserValues;
import java.util.List;

public class JdbcLookupProcessorConfigBean {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "SQL Query",
      description = "SELECT <column>, ... FROM <table name> WHERE <column> <operator>  <expression>",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 20,
      group = "JDBC"
   )
   public String query;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Validate Column Mappings",
      description = "Requires that all columns listed in the Column Mappings configuration exist in the database",
      displayPosition = 29,
      group = "JDBC"
   )
   public boolean validateColumnMappings;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Column Mappings",
      defaultValue = "[]",
      description = "Mappings from column names to field names",
      displayPosition = 30,
      group = "JDBC"
   )
   @ListBeanModel
   public List columnMappings;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values",
      defaultValue = "FIRST_ONLY",
      displayPosition = 35,
      group = "JDBC"
   )
   @ValueChooserModel(MultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Missing Values Behavior",
      description = "How to handle missing values when no default value is defined.",
      defaultValue = "PASS_RECORD_ON",
      displayPosition = 37,
      group = "JDBC"
   )
   @ValueChooserModel(MissingValuesBehaviorChooserValues.class)
   public MissingValuesBehavior missingValuesBehavior;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Clob Size (Characters)",
      displayPosition = 40,
      group = "JDBC"
   )
   public int maxClobSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Blob Size (Bytes)",
      displayPosition = 50,
      group = "JDBC"
   )
   public int maxBlobSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      label = "On Unknown Type",
      description = "Action that should be performed when an unknown type is detected in the result set.",
      defaultValue = "STOP_PIPELINE",
      displayPosition = 230,
      group = "ADVANCED"
   )
   @ValueChooserModel(UnknownTypeActionChooserValues.class)
   public UnknownTypeAction unknownTypeAction;

   public JdbcLookupProcessorConfigBean() {
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
      this.missingValuesBehavior = MissingValuesBehavior.DEFAULT;
      this.unknownTypeAction = UnknownTypeAction.STOP_PIPELINE;
   }
}
