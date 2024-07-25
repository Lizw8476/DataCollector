package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.PostProcessingOptions;

public class GCSPostProcessingConfig implements GCSPostProcessing {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Post Processing Option",
      description = "Action to take after processing an object",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(GCSPostProcessingChooserValues.class)
   public PostProcessingOptions postProcessingOption;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MOVE_TO_PREFIX",
      label = "Archiving Option",
      displayPosition = 20,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   @ValueChooserModel(GCSArchivingOptionChooserValues.class)
   public GCSArchivingOption archivingOption;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Post Process Prefix",
      description = "Objects will be moved/copied into this prefix",
      displayPosition = 30,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   public String postProcessPrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Post Process Bucket",
      description = "Objects will be moved/copied into this bucket",
      displayPosition = 40,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "archivingOption",
      triggeredByValue = {"MOVE_TO_BUCKET", "COPY_TO_BUCKET"}
   )
   public String postProcessBucket;

   public PostProcessingOptions getPostProcessingOption() {
      return this.postProcessingOption;
   }

   public GCSArchivingOption getGCSArchivingOption() {
      return this.archivingOption;
   }

   public String getPostProcessPrefix() {
      return this.postProcessPrefix;
   }

   public String getPostProcessBucket() {
      return this.postProcessBucket;
   }
}
