package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.config.PostProcessingOptions;

@LimitedPrivate
@Unstable
public class S3ErrorConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Error Handling Option",
      description = "Action to take when an error is encountered",
      displayPosition = 10,
      group = "#0"
   )
   @ValueChooserModel(S3PostProcessingChooserValues.class)
   public PostProcessingOptions errorHandlingOption;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MOVE_TO_PREFIX",
      label = "Archiving Option",
      displayPosition = 20,
      group = "#0",
      dependsOn = "errorHandlingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   @ValueChooserModel(S3ArchivingOptionChooserValues.class)
   public S3ArchivingOption archivingOption;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Error Prefix",
      description = "Objects in error will be moved/copied into this prefix",
      displayPosition = 30,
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
      displayPosition = 40,
      group = "#0",
      dependsOn = "archivingOption",
      triggeredByValue = {"MOVE_TO_BUCKET", "COPY_TO_BUCKET"}
   )
   public String errorBucket;
}
