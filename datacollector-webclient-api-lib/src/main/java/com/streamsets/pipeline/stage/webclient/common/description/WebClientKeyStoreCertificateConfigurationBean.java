package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.webclient.common.constant.ConfigurationDefaults;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientKeyStoreCertificateConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientKeyStoreCertificateConfigurationBean implements WebClientInitialization, WebClientKeyStoreCertificateConfiguration {
   @ConfigDef(
      defaultValue = "",
      description = "Certificate in the SSL keystore certificate chain.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Connection",
      label = "Certificate",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue tlsKeyStoreCertificate;

   public WebClientKeyStoreCertificateConfigurationBean() {
      this.tlsKeyStoreCertificate = ConfigurationDefaults.tlsKeyStoreCertificate_VALUE;
   }

   public CredentialValue tlsKeyStoreCertificate() {
      return this.tlsKeyStoreCertificate;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
