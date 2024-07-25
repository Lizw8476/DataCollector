package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SnowflakeOnErrorConfigSnowpipe {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Snowpipe Error Behavior",
      defaultValue = "DEFAULT",
      description = "Sets the Snowpipe On Error behavior, which determines the action to take when write errors occur. Used after internal error handling takes place.",
      displayPosition = 90,
      group = "#0"
   )
   @ValueChooserModel(SnowflakeCopyOnErrorPipeOptionsChooserValues.class)
   public SnowflakeCopyOnErrorPipeOptions onErrorOption;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Snowpipe Skip File On Error",
      defaultValue = "FIRST",
      description = "Skips processing a file based on the specified error records",
      displayPosition = 91,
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
      label = "Snowpipe Max Error Records",
      description = "Number of error records to allow before skipping processing a file",
      min = 1L,
      displayPosition = 92,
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
      label = "Snowpipe Max Error Record Percentage",
      description = "Percentage of error records to allow before skipping processing a file",
      min = 1L,
      max = 100L,
      displayPosition = 93,
      group = "#0",
      dependencies = {@Dependency(
   configName = "skipFileOption",
   triggeredByValues = {"PERCENTAGE"}
)}
   )
   public int skipFilePercentage;

   public String getOnError() {
      String selectedOnErrorOption = this.onErrorOption.name();
      if (this.onErrorOption == SnowflakeCopyOnErrorPipeOptions.SKIP_FILE) {
         if (this.skipFileOption == SnowflakeSkipFileOptions.NUMBER) {
            selectedOnErrorOption = selectedOnErrorOption + "_" + this.skipFileRows;
         } else if (this.skipFileOption == SnowflakeSkipFileOptions.PERCENTAGE) {
            selectedOnErrorOption = "'" + selectedOnErrorOption + "_" + this.skipFilePercentage + "%'";
         }
      }

      return selectedOnErrorOption;
   }
}
