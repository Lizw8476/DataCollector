package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.aws.AwsRegionChooserValues;

public class InitScriptContent {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Script Type",
      description = "Script type and location",
      displayPosition = 1,
      defaultValue = "DBFS_PIPELINE",
      lines = 5
   )
   @ValueChooserModel(InitScriptChooserValues.class)
   public InitScriptType scriptType;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "DBFS Script",
      description = "Content of a DBFS init script",
      displayPosition = 2,
      defaultValue = "",
      dependsOn = "scriptType",
      triggeredByValue = {"DBFS_PIPELINE"},
      lines = 5
   )
   public String script;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "DBFS Script Location",
      description = "Location of an existing DBFS script",
      displayPosition = 2,
      defaultValue = "",
      dependsOn = "scriptType",
      triggeredByValue = {"DBFS_LOCATION"}
   )
   public String scriptLocationDBFS;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "S3 Script Location",
      description = "Location of an existing S3 script",
      displayPosition = 2,
      defaultValue = "",
      dependsOn = "scriptType",
      triggeredByValue = {"S3_LOCATION"}
   )
   public String scriptLocationS3;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "ABFSS Script Location",
      description = "Location of an existing ABFSS script",
      displayPosition = 2,
      defaultValue = "",
      dependsOn = "scriptType",
      triggeredByValue = {"ABFSS_LOCATION"}
   )
   public String scriptLocationAbfss;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "AWS Region",
      description = "AWS region for the script",
      displayPosition = 3,
      dependsOn = "scriptType",
      triggeredByValue = {"S3_LOCATION"}
   )
   @ValueChooserModel(AwsRegionChooserValues.class)
   public AwsRegion region;

   public InitScriptContent() {
      this.scriptType = InitScriptType.DBFS_PIPELINE;
   }
}
