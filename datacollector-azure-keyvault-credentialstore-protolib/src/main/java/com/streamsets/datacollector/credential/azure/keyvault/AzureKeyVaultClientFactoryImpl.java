package com.streamsets.datacollector.credential.azure.keyvault;

public class AzureKeyVaultClientFactoryImpl implements AzureKeyVaultClientFactory {
   public AzureKeyVaultClient create(String clientId, String clientSecret) {
      return new AzureKeyVaultClient(clientId, clientSecret);
   }
}
