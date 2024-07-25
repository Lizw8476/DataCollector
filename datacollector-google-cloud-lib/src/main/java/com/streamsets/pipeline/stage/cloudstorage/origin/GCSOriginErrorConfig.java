package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.PostProcessingOptions;

public class GCSOriginErrorConfig implements GCSPostProcessing {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Error Handling Option",
      description = "Action to take when an error is encountered",
      displayPosition = 200,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(GCSPostProcessingChooserValues.class)
   public PostProcessingOptions errorHandlingOption;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MOVE_TO_PREFIX",
      label = "Archiving Option",
      displayPosition = 201,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "errorHandlingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   @ValueChooserModel(GCSArchivingOptionChooserValues.class)
   public GCSArchivingOption archivingOption;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Error Prefix",
      description = "Objects in error will be moved/copied into this prefix",
      displayPosition = 202,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "errorHandlingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   public String errorPrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Error Bucket",
      description = "Objects in error will be moved/copied into this bucket",
      displayPosition = 203,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "archivingOption",
      triggeredByValue = {"MOVE_TO_BUCKET", "COPY_TO_BUCKET"}
   )
   public String errorBucket;

   public PostProcessingOptions getPostProcessingOption() {
      return this.errorHandlingOption;
   }

   public GCSArchivingOption getGCSArchivingOption() {
      return this.archivingOption;
   }

   public String getPostProcessPrefix() {
      return this.errorPrefix;
   }

   public String getPostProcessBucket() {
      return this.errorBucket;
   }
}
