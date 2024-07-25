package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientSecureCipherSuiteConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientSecureCipherSuiteConfigurationBean implements WebClientInitialization, WebClientSecureCipherSuiteConfiguration {
   @ConfigDef(
      defaultValue = "",
      description = "Secure cipher suite.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Connection",
      label = "Cipher",
      required = true,
      type = Type.STRING
   )
   public String tlsSecureCipherSuite;

   public String tlsSecureCipherSuite() {
      return this.tlsSecureCipherSuite;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
