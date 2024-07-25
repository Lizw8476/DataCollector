package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.api.credential.CredentialValue;

public interface WebClientParameterConfiguration {
   String additionalParameterName();

   CredentialValue additionalParameterValue();
}
