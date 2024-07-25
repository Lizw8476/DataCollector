package com.streamsets.pipeline.stage.origin.client;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.client.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientSourceConfigBean;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import java.util.List;

public abstract class AzureStorageClientSourceConfigBean extends SpoolerClientSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Results per Page",
      defaultValue = "500",
      description = "Requested number of objects per page. Smaller values result in more pages but more efficient error recovery.",
      displayPosition = 114,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int maxResultsPerPage = 500;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Timeout (ms)",
      defaultValue = "-1",
      description = "Max time allowed for return of objects. A negative value indicates no limit. More time is required for more pages.",
      displayPosition = 115,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      min = -1L
   )
   public long timeout = -1L;
   @ConfigDefBean(
      groups = {"POST_PROCESSING"}
   )
   public PostProcessingConfigBean postProcessingConfig;
   @ConfigDefBean(
      groups = {"ERROR_HANDLING"}
   )
   public ErrorProcessingConfigBean errorConfig;

   public ClientAccessor initImpl(Stage.Context context, List issues) {
      ClientAccessor accessor = this.createClientAccessor();
      accessor.init(context, issues);
      if (issues.isEmpty()) {
         this.postProcessingConfig.init(context, issues, accessor, this.getDelimiter());
         this.errorConfig.init(context, issues, accessor, this.getDelimiter());
      }

      if (this.errorConfig.errorHandlingOption == PostProcessingOptions.NONE && this.postProcessingConfig.postProcessing != PostProcessingOptions.NONE) {
         issues.add(context.createConfigIssue(Groups.ERROR_HANDLING.name(), "conf.errorConfig.errorHandlingOption", Errors.ADLS_03, new Object[]{this.errorConfig.errorHandlingOption, this.postProcessingConfig.postProcessing}));
      }

      return accessor;
   }
}
