package com.streamsets.pipeline.hbase.api.common.processor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;

public class HBaseLookupParameterConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Row Expression",
      description = "An EL expression defining the row to use for a lookup.",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String rowExpr;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Column Expression",
      description = "An EL expression defining the column. Use format <COLUMNFAMILY>:<QUALIFIER>. The column family must exist",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String columnExpr;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "TimeStamp Expression",
      description = "An EL expression defining the timestamp to use for a lookup.",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 15,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String timestampExpr = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Output Field",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String outputFieldPath;
}
