package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.config.PostProcessingOptions;

@LimitedPrivate
@Unstable
public class S3PostProcessingConfig {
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
   @ValueChooserModel(S3PostProcessingChooserValues.class)
   public PostProcessingOptions postProcessing;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MOVE_TO_PREFIX",
      label = "Archiving Option",
      displayPosition = 20,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessing",
      triggeredByValue = {"ARCHIVE"}
   )
   @ValueChooserModel(S3ArchivingOptionChooserValues.class)
   public S3ArchivingOption archivingOption;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Post Process Prefix",
      description = "Objects will be moved/copied into this prefix",
      displayPosition = 30,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessing",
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
}
