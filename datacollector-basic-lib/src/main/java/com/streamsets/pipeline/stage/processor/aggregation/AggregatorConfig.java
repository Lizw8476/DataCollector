package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;

public class AggregatorConfig {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Enabled",
      description = "Enable the aggregation configuration",
      displayPosition = 0,
      group = "AGGREGATIONS"
   )
   public boolean enabled;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Name",
      description = "When there are multiple aggregations, the names identify them uniquely",
      displayPosition = 5,
      group = "AGGREGATIONS"
   )
   public String aggregationName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Aggregation Title",
      description = "Enter the title you want to see in the metrics view for this aggregation",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "AGGREGATIONS"
   )
   public String aggregationTitle;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Filter",
      description = "Select to enable filtering records for aggregation",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "AGGREGATIONS"
   )
   public boolean filter;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Filter Predicate",
      description = "An expression to filter records for aggregation",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "filter",
      triggeredByValue = {"true"},
      group = "AGGREGATIONS"
   )
   public String filterPredicate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Aggregation Function",
      description = " ",
      defaultValue = "COUNT",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "AGGREGATIONS"
   )
   @ValueChooserModel(AggregationFunctionsChooserValues.class)
   public AggregationFunction aggregationFunction;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "1",
      label = "Aggregation Expression",
      description = "The resulting value of this expression will be aggregated",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "AGGREGATIONS",
      dependsOn = "aggregationFunction",
      triggeredByValue = {"AVG_DOUBLE", "AVG_INTEGER", "STD_DEV", "MIN_DOUBLE", "MIN_INTEGER", "MAX_DOUBLE", "MAX_INTEGER", "SUM_DOUBLE", "SUM_INTEGER"}
   )
   public String aggregationExpression;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Group By",
      description = "",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "AGGREGATIONS"
   )
   public boolean groupBy;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Group By Expression",
      description = "Aggregations will be grouped by the resulting values of this expression",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "groupBy",
      triggeredByValue = {"true"},
      group = "AGGREGATIONS"
   )
   public String groupByExpression;
}
