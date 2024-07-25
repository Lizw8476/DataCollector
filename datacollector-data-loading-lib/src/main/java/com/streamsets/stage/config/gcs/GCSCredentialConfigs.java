package com.streamsets.stage.config.gcs;

import com.google.api.gax.core.CredentialsProvider;
import com.streamsets.pipeline.api.credential.CredentialValue;

public interface GCSCredentialConfigs {
   CredentialsProvider getCredentialsProvider();

   String getPath();

   String getProjectId();

   CredentialValue getCredentialsFileContent();
}
