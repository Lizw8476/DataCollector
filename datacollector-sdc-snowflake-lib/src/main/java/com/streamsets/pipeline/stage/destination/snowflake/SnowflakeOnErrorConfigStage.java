package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SnowflakeOnErrorConfigStage {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Error Behavior",
      defaultValue = "DEFAULT",
      description = "Sets the Snowflake On Error behavior, which determines the action to take when errors occur. Used after Snowflake error handling takes place.",
      displayPosition = 911,
      group = "#0"
   )
   @ValueChooserModel(SnowflakeCopyOnErrorOptionsChooserValues.class)
   public SnowflakeCopyOnErrorOptions onErrorOption;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Skip File On Error",
      defaultValue = "FIRST",
      description = "Skips processing a file based on the specified error records",
      displayPosition = 912,
      group = "#0",
      dependencies = {@Dependency(
   configName = "onErrorOption",
   triggeredByValues = {"SKIP_FILE"}
)}
   )
   @ValueChooserModel(SnowflakeSkipFileOptionsChooserValues.class)
   public SnowflakeSkipFileOptions skipFileOption;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Max Error Records",
      description = "Number of error records to allow before skipping processing a file",
      min = 1L,
      displayPosition = 913,
      group = "#0",
      dependencies = {@Dependency(
   configName = "skipFileOption",
   triggeredByValues = {"NUMBER"}
)}
   )
   public int skipFileRows;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Max Error Record Percentage",
      description = "Percentage of error records to allow before skipping processing a file",
      min = 1L,
      max = 100L,
      displayPosition = 914,
      group = "#0",
      dependencies = {@Dependency(
   configName = "skipFileOption",
   triggeredByValues = {"PERCENTAGE"}
)}
   )
   public int skipFilePercentage;

   public String getOnError() {
      String selectedOnErrorOption = this.onErrorOption.name();
      if (this.onErrorOption == SnowflakeCopyOnErrorOptions.SKIP_FILE) {
         if (this.skipFileOption == SnowflakeSkipFileOptions.NUMBER) {
            selectedOnErrorOption = selectedOnErrorOption + "_" + this.skipFileRows;
         } else if (this.skipFileOption == SnowflakeSkipFileOptions.PERCENTAGE) {
            selectedOnErrorOption = "'" + selectedOnErrorOption + "_" + this.skipFilePercentage + "%'";
         }
      }

      return selectedOnErrorOption;
   }
}
