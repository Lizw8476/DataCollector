package com.streamsets.datacollector.util.credential;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ElUtil;
import java.util.Optional;
import org.apache.commons.lang3.tuple.Pair;

class EncryptingCredentialConfigHandler implements CredentialConfigHandler {
   private final String managedCredentialName;
   private final CredentialStoresTask credentialStoreTask;

   EncryptingCredentialConfigHandler(CredentialStoresTask credentialStoreTask, Configuration configuration) {
      this.credentialStoreTask = credentialStoreTask;
      this.managedCredentialName = configuration.get("auto.managed.default.credentialStores", "");
   }

   public Object handleCredential(Pair<ConfigDefinition, Object> configDefinitionValue, ConfigContext configContext) {
      return Optional.ofNullable(credentialStoreTask.getDefaultManagedCredentialStore()).map(managedCredentialStore -> {
         boolean isElAndNotPlainText = ElUtil.isElString(configDefinitionValue.getRight());
         if (!isElAndNotPlainText) {
            String secretName = PipelineCredentialHandler.generateSecretName(configContext.getPipelineId(),
                    configContext.getStageId(),
                    configContext.getConfigName()
            );
            managedCredentialStore.store(
                    CredentialStoresTask.DEFAULT_SDC_GROUP_AS_LIST,
                    secretName,
                    (String) configDefinitionValue.getRight()
            );
            return (Object) String.format(
                    PipelineCredentialHandler.CREDENTIAL_EL_TEMPLATE,
                    managedCredentialName,
                    CredentialStoresTask.DEFAULT_SDC_GROUP,
                    secretName
            );
         }
         return null;
      }).orElse(configDefinitionValue.getRight());
   }
}
