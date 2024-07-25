package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.webclient.common.constant.ConfigurationDefaults;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientParameterConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientParameterConfigurationBean implements WebClientInitialization, WebClientParameterConfiguration {
   @ConfigDef(
      defaultValue = "",
      description = "Name of the parameter.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Connection",
      label = "Name",
      required = true,
      type = Type.STRING
   )
   public String additionalParameterName;
   @ConfigDef(
      defaultValue = "",
      description = "Value of the parameter.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      group = "Connection",
      label = "Value",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue additionalParameterValue;

   public WebClientParameterConfigurationBean() {
      this.additionalParameterValue = ConfigurationDefaults.additionalParameterValue_VALUE;
   }

   public String additionalParameterName() {
      return this.additionalParameterName;
   }

   public CredentialValue additionalParameterValue() {
      return this.additionalParameterValue;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
