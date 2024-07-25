package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.webclient.common.constant.ConfigurationDefaults;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientSecurityHeaderConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientSecurityHeaderConfigurationBean implements WebClientInitialization, WebClientSecurityHeaderConfiguration {
   @ConfigDef(
      defaultValue = "",
      description = "Name of the header.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Request",
      label = "Name",
      required = true,
      type = Type.STRING
   )
   public String securityHeaderName;
   @ConfigDef(
      defaultValue = "",
      description = "Value of the header.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      group = "Request",
      label = "Value",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue securityHeaderValue;

   public WebClientSecurityHeaderConfigurationBean() {
      this.securityHeaderValue = ConfigurationDefaults.securityHeaderValue_VALUE;
   }

   public String securityHeaderName() {
      return this.securityHeaderName;
   }

   public CredentialValue securityHeaderValue() {
      return this.securityHeaderValue;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
