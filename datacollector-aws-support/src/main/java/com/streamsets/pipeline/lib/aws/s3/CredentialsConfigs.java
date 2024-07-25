package com.streamsets.pipeline.lib.aws.s3;

import com.streamsets.pipeline.api.credential.CredentialValue;

public interface CredentialsConfigs {
   CredentialValue getAccessKey();

   CredentialValue getSecretKey();
}
