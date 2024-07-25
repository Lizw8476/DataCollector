package com.streamsets.pipeline.stage.origin.client;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOption;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOptionChooserValues;
import com.streamsets.pipeline.lib.dirspooler.client.ErrorProcessingConfigs;
import com.streamsets.pipeline.lib.dirspooler.client.PostProcessingChooserValues;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.utils.SpoolerUtils;
import java.util.List;

@LimitedPrivate
@Unstable
public class ErrorProcessingConfigBean implements ErrorProcessingConfigs {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Error Handling Option",
      description = "Action to take when an error is encountered",
      displayPosition = 10,
      group = "#0"
   )
   @ValueChooserModel(PostProcessingChooserValues.class)
   public PostProcessingOptions errorHandlingOption;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MOVE_TO",
      label = "Archiving Option",
      displayPosition = 20,
      group = "#0",
      dependsOn = "errorHandlingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   @ValueChooserModel(ArchivingOptionChooserValues.class)
   public ArchivingOption archivingOption;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Error Path",
      description = "Path where objects are moved or copied during error handling",
      displayPosition = 30,
      group = "#0",
      dependsOn = "errorHandlingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   public String errorPrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Error Container",
      description = "Container where objects are moved or copied during error handling",
      displayPosition = 40,
      group = "#0",
      dependsOn = "errorHandlingOption",
      triggeredByValue = {"ARCHIVE"}
   )
   public String errorContainer;

   public void init(Stage.Context context, List issues, ClientAccessor accessor, String delimiter) {
      this.errorPrefix = SpoolerUtils.normalizePrefix(this.errorPrefix, delimiter);
      if (this.errorHandlingOption == PostProcessingOptions.ARCHIVE && this.errorContainer != null && !this.errorContainer.equals("")) {
         accessor.validateLocation(context, issues, this.errorContainer, Groups.ERROR_HANDLING.name(), "conf.errorConfig.errorContainer");
      }

   }

   public PostProcessingOptions getErrorHandlingOption() {
      return this.errorHandlingOption;
   }

   public ArchivingOption getArchivingOption() {
      return this.archivingOption;
   }

   public String getNewLocation() {
      return this.errorContainer;
   }

   public String getNewPrefix() {
      return this.errorPrefix;
   }
}
