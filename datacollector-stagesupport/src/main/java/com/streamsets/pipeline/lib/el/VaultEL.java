package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.ext.DataCollectorServices;

/** @deprecated */
@Deprecated
public class VaultEL {
   public static final String PREFIX = "vault";
   private static final String VAULT_CREDENTIAL_STORE_KEY = "com.streamsets.datacollector.vaultELs.credentialStore";
   private static final CredentialStore vaultCredentialStore;

   private VaultEL() {
   }

   @ElFunction(
      prefix = "vault",
      name = "read",
      description = "Retrieves the value of the specified path in Vault."
   )
   public static String read(@ElParam("path") String path, @ElParam("key") String key) {
      return read(path, key, 0L);
   }

   @ElFunction(
      prefix = "vault",
      name = "readWithDelay",
      description = "Retrieves the value of the specified path in Vault and waits for delay milliseconds.Primarily for AWS since generated credentials can take 5-10 seconds before they are ready for use."
   )
   public static String read(@ElParam("path") String path, @ElParam("key") String key, @ElParam("delay") long delay) {
      if (vaultCredentialStore == null) {
         throw new RuntimeException("There is no VaultCredentialStore configured for use with the vault EL functions");
      } else {
         try {
            return vaultCredentialStore.get("all", path + "@" + key, "delay=" + delay).get();
         } catch (StageException var5) {
            throw new RuntimeException(var5);
         }
      }
   }

   static {
      DataCollectorServices services = DataCollectorServices.instance();
      vaultCredentialStore = (CredentialStore)services.get("com.streamsets.datacollector.vaultELs.credentialStore");
   }
}
