package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;
import java.util.stream.Collectors;

public class AggregationConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ROLLING",
      label = "Window Type",
      description = "",
      group = "AGGREGATIONS",
      displayPosition = 5,
      displayMode = DisplayMode.BASIC,
      elDefs = {TimeConstantsEL.class}
   )
   @ValueChooserModel(WindowTypeChooserValues.class)
   public WindowType windowType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TW_5S",
      label = "Time Window",
      description = "",
      group = "AGGREGATIONS",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      elDefs = {TimeConstantsEL.class},
      dependsOn = "windowType",
      triggeredByValue = {"ROLLING"}
   )
   @ValueChooserModel(TimeWindowChooserValues.class)
   public TimeWindow timeWindow;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TW_5S",
      label = "Time Window",
      description = "",
      group = "AGGREGATIONS",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      elDefs = {TimeConstantsEL.class},
      dependsOn = "windowType",
      triggeredByValue = {"SLIDING"}
   )
   @ValueChooserModel(WindowLengthChooserValues.class)
   public TimeWindow windowLength;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Time Zone",
      description = "Time zone to use for time windows",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "AGGREGATIONS"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "3",
      label = "Number of Time Windows to Remember",
      description = "",
      group = "AGGREGATIONS",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      max = 10L,
      dependsOn = "windowType",
      triggeredByValue = {"ROLLING"}
   )
   public int timeWindowsToRemember;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Aggregations",
      defaultValue = "",
      description = "",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "AGGREGATIONS"
   )
   @ListBeanModel
   public List<AggregatorConfig> aggregatorConfigs;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "All Aggregators Event",
      description = "Produce one event record for all aggregations computed by this processor",
      group = "EVENTS",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public boolean allAggregatorsEvent;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Per Aggregator Events",
      description = "Produce one record for each aggregation computed by this processor",
      group = "EVENTS",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public boolean perAggregatorEvents;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Produce Event Record with Text Field",
      description = "When this option is chosen the aggregation data is written in a String field as a JSON string in the event record",
      group = "EVENTS",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public boolean eventRecordWithTextField;
   private TimeZone timeZone;

   protected List init(Processor.Context context) {
      List configIssues = new ArrayList();
      this.timeZone = TimeZone.getTimeZone(this.timeZoneID);
      List aggregateConfigNames = new ArrayList();
      this.aggregatorConfigs.forEach((aggregatorConfig) -> {
         aggregateConfigNames.add(aggregatorConfig.aggregationName);
      });
      List duplicates = (List)aggregateConfigNames.stream().distinct().filter((entry) -> {
         return Collections.frequency(aggregateConfigNames, entry) > 1;
      }).collect(Collectors.toList());
      if (duplicates.size() > 0) {
         configIssues.add(context.createConfigIssue(Groups.AGGREGATIONS.name(), "config.aggregatorConfigs", Errors.AGGREGATOR_00, new Object[]{String.join(", ", duplicates)}));
      }

      return configIssues;
   }

   public TimeZone getTimeZone() {
      return this.timeZone;
   }

   public int getNumberOfTimeWindows() {
      return this.windowType == WindowType.ROLLING ? this.timeWindowsToRemember : this.windowLength.getNumberOfMicroTimeWindows();
   }

   public TimeWindow getRollingTimeWindow() {
      return this.windowType == WindowType.ROLLING ? this.timeWindow : this.windowLength.getMicroTimeWindow();
   }

   public String getTimeWindowLabel() {
      return this.windowType == WindowType.ROLLING ? this.timeWindow.getLabel() : this.windowLength.getLabel();
   }
}
