package com.streamsets.pipeline.lib.datawarehouse.azure.accessor;

import com.streamsets.pipeline.api.credential.CredentialValue;

public interface AzureCredentialConfigs {
   boolean isUseAccountNameAndKey();

   String getAccountName();

   CredentialValue getAccountKey();

   CredentialValue getClientId();

   CredentialValue getClientKey();

   CredentialValue getTenantId();
}
