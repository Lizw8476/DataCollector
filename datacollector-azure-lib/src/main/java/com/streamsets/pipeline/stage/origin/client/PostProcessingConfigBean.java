package com.streamsets.pipeline.stage.origin.client;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOption;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOptionChooserValues;
import com.streamsets.pipeline.lib.dirspooler.client.PostProcessingChooserValues;
import com.streamsets.pipeline.lib.dirspooler.client.PostProcessingConfigs;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.utils.SpoolerUtils;
import java.util.List;

@LimitedPrivate
@Unstable
public class PostProcessingConfigBean implements PostProcessingConfigs {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Post-Processing Option",
      description = "Action to take after processing an object",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(PostProcessingChooserValues.class)
   public PostProcessingOptions postProcessing;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MOVE_TO",
      label = "Archiving Option",
      displayPosition = 20,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessing",
      triggeredByValue = {"ARCHIVE"}
   )
   @ValueChooserModel(ArchivingOptionChooserValues.class)
   public ArchivingOption archivingOption;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Post-Processing Path",
      description = "Path where objects are moved or copied during post processing",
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
      label = "Post-Processing Container",
      description = "Container where objects are moved or copied during post processing",
      displayPosition = 40,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessing",
      triggeredByValue = {"ARCHIVE"}
   )
   public String postProcessContainer;

   public void init(Stage.Context context, List issues, ClientAccessor accessor, String delimiter) {
      this.postProcessPrefix = SpoolerUtils.normalizePrefix(this.postProcessPrefix, delimiter);
      if (this.postProcessing == PostProcessingOptions.ARCHIVE && this.postProcessContainer != null && !this.postProcessContainer.equals("")) {
         accessor.validateLocation(context, issues, this.postProcessContainer, Groups.POST_PROCESSING.name(), "conf.postProcessingConfig.postProcessContainer");
      }

   }

   public PostProcessingOptions getPostProcessingOption() {
      return this.postProcessing;
   }

   public ArchivingOption getArchivingOption() {
      return this.archivingOption;
   }

   public String getNewLocation() {
      return this.postProcessContainer;
   }

   public String getNewPrefix() {
      return this.postProcessPrefix;
   }
}
