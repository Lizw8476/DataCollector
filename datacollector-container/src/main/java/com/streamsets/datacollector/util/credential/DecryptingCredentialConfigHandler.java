package com.streamsets.datacollector.util.credential;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.Optional;
import org.apache.commons.lang3.tuple.Pair;

class DecryptingCredentialConfigHandler implements CredentialConfigHandler {
   private final CredentialStoresTask credentialStoresTask;
   private final Configuration configuration;

   DecryptingCredentialConfigHandler(CredentialStoresTask credentialStoresTask, Configuration configuration) {
      this.credentialStoresTask = credentialStoresTask;
      this.configuration = configuration;
   }

   public Object handleCredential(Pair<ConfigDefinition, Object> configDefinitionValue, ConfigContext configContext) {
      return Optional.ofNullable(this.credentialStoresTask.getDefaultManagedCredentialStore()).map((managedCredentialStore) -> {
         boolean isManagedCredential = configDefinitionValue.getRight().toString().startsWith(String.format("${credential:get('%s',", this.configuration.get("auto.managed.default.credentialStores", "")));
         if (isManagedCredential) {
            String secretName = PipelineCredentialHandler.generateSecretName(configContext.getPipelineId(), configContext.getStageId(), configContext.getConfigName());
            CredentialValue value = managedCredentialStore.get("all", secretName, "");
            return Optional.ofNullable((Object)value.get()).orElse("");
         } else {
            return null;
         }
      }).orElse(configDefinitionValue.getRight());
   }
}
