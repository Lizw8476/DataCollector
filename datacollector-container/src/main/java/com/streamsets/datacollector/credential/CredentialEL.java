package com.streamsets.datacollector.credential;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;

public class CredentialEL {
   private static Map credentialStores;
   private static final String PREFIX = "credential";

   public static void setCredentialStores(Map stores) {
      credentialStores = stores;
   }

   @VisibleForTesting
   static Map getCredentialStores() {
      Utils.checkState(credentialStores != null, "credentialStores not set");
      return credentialStores;
   }

   private CredentialEL() {
   }

   @ElFunction(
      prefix = "credential",
      name = "get",
      description = "Retrieves the credential of the specified key frmn the specified store. The user must belong the specified group",
      implicitOnly = true
   )
   public static CredentialValue get(@ElParam("storeId") String storeId, @ElParam("userGroup") String userGroup, @ElParam("name") String name) {
      CredentialStore store = (CredentialStore)getCredentialStores().get(storeId);
      if (store == null) {
         throw new RuntimeException(String.format("Undefined '%s' credential store", storeId));
      } else {
         try {
            return store.get(userGroup, name, "");
         } catch (StageException var5) {
            return (CredentialValue)_throw(var5);
         }
      }
   }

   @ElFunction(
      prefix = "credential",
      name = "getWithOptions",
      description = "Retrieves the credential of the specified key from the specified store with store specific options. The user must belong the specified group.",
      implicitOnly = true
   )
   public static CredentialValue getWithOptions(@ElParam("storeId") String storeId, @ElParam("userGroup") String userGroup, @ElParam("name") String name, @ElParam("storeOptions") String options) {
      CredentialStore store = (CredentialStore)getCredentialStores().get(storeId);
      if (store == null) {
         throw new RuntimeException(String.format("Undefined '%s' credential store", storeId));
      } else {
         try {
            return store.get(userGroup, name, options);
         } catch (StageException var6) {
            return (CredentialValue)_throw(var6);
         }
      }
   }

   private static <T, E extends Exception> T _throw(Throwable e) throws E {
      throw (E)e;
   }
}
