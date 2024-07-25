package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientOutputConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public abstract class WebClientOutputConfigurationBean implements WebClientInitialization, WebClientOutputConfiguration {
   @ConfigDef(
      description = "",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Output",
      label = "Placeholder",
      required = true,
      type = Type.BOOLEAN
   )
   public boolean placeholder;

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }
}
