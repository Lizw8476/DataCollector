package com.streamsets.datacollector.credential.aws.secrets.manager;

import com.amazonaws.secretsmanager.caching.SecretCache;
import com.amazonaws.services.secretsmanager.model.AWSSecretsManagerException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.io.IOException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AWSSecretsManagerCredentialValue implements CredentialValue {
   private static final Logger LOG = LoggerFactory.getLogger(AWSSecretsManagerCredentialValue.class);
   private final String name;
   private final String key;
   private final boolean alwaysRefresh;
   private final SecretCache secretCache;

   AWSSecretsManagerCredentialValue(String name, String key, boolean alwaysRefresh, SecretCache secretCache) {
      this.name = name;
      this.key = key;
      this.alwaysRefresh = alwaysRefresh;
      this.secretCache = secretCache;
      LOG.debug("Created AWSSecretsManagerCredentialValue with name '{}', key '{}', and alwaysRefresh '{}'", new Object[]{name, key, alwaysRefresh});
   }

   public String get() {
      if (this.alwaysRefresh) {
         try {
            LOG.trace("Force refreshing '{}'", this.name);
            this.secretCache.refreshNow(this.name);
         } catch (InterruptedException var3) {
            LOG.warn("Encountered InterruptedException while refreshing credential '{}'", this.name, var3);
         }
      }

      try {
         String json = this.secretCache.getSecretString(this.name);
         if (json == null) {
            throw new StageException(Errors.AWS_SECRETS_MANAGER_CRED_STORE_02, new Object[]{this.name});
         } else {
            return parseJSONAndGetValue(json, this.key, this.name);
         }
      } catch (AWSSecretsManagerException var2) {
         throw new StageException(Errors.AWS_SECRETS_MANAGER_CRED_STORE_03, new Object[]{this.name, var2});
      }
   }

   public String toString() {
      return "AWSSecretsManagerCredentialValue{name='".concat(this.name).concat("', key='").concat(this.key).concat("', alwaysRefresh=").concat(String.valueOf(this.alwaysRefresh)).concat("'}");
   }

   private static String parseJSONAndGetValue(String json, String key, String name) {
      try {
         ObjectMapper mapper = new ObjectMapper();
         Map map = (Map)mapper.readValue(json, Map.class);
         String value = map.get(key) == null ? null : map.get(key).toString();
         if (value == null) {
            throw new StageException(Errors.AWS_SECRETS_MANAGER_CRED_STORE_04, new Object[]{key, name});
         } else {
            return value;
         }
      } catch (IOException var6) {
         throw new StageException(Errors.AWS_SECRETS_MANAGER_CRED_STORE_04, new Object[]{key, name, var6});
      }
   }
}
