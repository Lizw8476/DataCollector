package com.streamsets.pipeline.lib.waveanalytics;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.salesforce.ForceConfigBean;

public class WaveAnalyticsConfigBean extends ForceConfigBean {
   public static final String APPEND_TIMESTAMP = "appendTimestamp";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Edgemart Alias",
      description = "The alias of a dataset, which must be unique across an organization.",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   public String edgemartAliasPrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Edgemart Container",
      description = "The name of the app that contains the dataset. If omitted, then the user's private app is used.",
      displayPosition = 105,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   public String edgemartContainer;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Append timestamp to alias",
      description = "Enable this to append a timestamp to the Edgemart Alias. This will avoid datasets overwriting each other.",
      displayPosition = 102,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   public boolean appendTimestamp = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "OVERWRITE",
      label = "Operation",
      description = "Indicates which operation to use when you’re loading data into the dataset.",
      displayPosition = 107,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   @ValueChooserModel(OperationChooserValues.class)
   public Operation operation;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Dataset Wait Time (secs)",
      description = "Max time to wait for new data before requesting that the dataset be processed.",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "FORCE"
   )
   public int datasetWaitTime;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Dataflow",
      description = "Enable to use a dataflow to combine successive datasets into one.",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   public boolean useDataflow;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "SalesEdgeEltWorkflow",
      label = "Dataflow Name",
      description = "Name of a dataflow to combine datasets into one. CAUTION - existing dataflow content will be overwritten!",
      displayPosition = 130,
      displayMode = DisplayMode.BASIC,
      dependsOn = "useDataflow",
      triggeredByValue = {"true"},
      group = "FORCE"
   )
   public String dataflowName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Run Dataflow After Upload",
      description = "Enable this to run the dataflow after each dataset is uploaded. Caution - ensure that your Dataset Wait Time is at least an hour or you will overrun the limit on dataflow runs!",
      displayPosition = 140,
      displayMode = DisplayMode.BASIC,
      dependsOn = "useDataflow",
      triggeredByValue = {"true"},
      group = "FORCE"
   )
   public boolean runDataflow;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Metadata JSON",
      description = "Metadata in JSON format, which describes the structure of the uploaded file.",
      displayPosition = 150,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   public String metadataJson;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Skip Recovery",
      description = "Enable to skip recovery of partial uploads",
      displayPosition = 160,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   public Boolean skipRecovery;

   public WaveAnalyticsConfigBean() {
      this.operation = Operation.OVERWRITE;
      this.datasetWaitTime = 0;
      this.runDataflow = false;
      this.metadataJson = "";
      this.skipRecovery = false;
   }
}
