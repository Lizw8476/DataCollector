package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.api.credential.CredentialValue;

public interface WebClientSecurityHeaderConfiguration {
   String securityHeaderName();

   CredentialValue securityHeaderValue();
}
