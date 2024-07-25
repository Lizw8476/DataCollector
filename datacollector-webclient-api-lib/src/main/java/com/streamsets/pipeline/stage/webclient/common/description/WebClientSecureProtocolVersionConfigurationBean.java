package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientSecureProtocolVersionConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientSecureProtocolVersionConfigurationBean implements WebClientInitialization, WebClientSecureProtocolVersionConfiguration {
   @ConfigDef(
      defaultValue = "",
      description = "Secure protocol version.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Connection",
      label = "Protocol",
      required = true,
      type = Type.STRING
   )
   public String tlsSecureProtocolVersion;

   public String tlsSecureProtocolVersion() {
      return this.tlsSecureProtocolVersion;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
