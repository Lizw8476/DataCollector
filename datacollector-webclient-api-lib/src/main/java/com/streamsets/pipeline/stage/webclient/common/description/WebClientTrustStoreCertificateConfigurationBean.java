package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.webclient.common.constant.ConfigurationDefaults;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientTrustStoreCertificateConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientTrustStoreCertificateConfigurationBean implements WebClientInitialization, WebClientTrustStoreCertificateConfiguration {
   @ConfigDef(
      defaultValue = "",
      description = "Certificate in the SSL truststore certificates list.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Connection",
      label = "Certificate",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue tlsTrustStoreCertificate;

   public WebClientTrustStoreCertificateConfigurationBean() {
      this.tlsTrustStoreCertificate = ConfigurationDefaults.tlsTrustStoreCertificate_VALUE;
   }

   public CredentialValue tlsTrustStoreCertificate() {
      return this.tlsTrustStoreCertificate;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
