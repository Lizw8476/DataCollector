package com.streamsets.datacollector.credential;

import com.streamsets.datacollector.config.CredentialStoreDefinition;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.credential.ManagedCredentialStore;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.Objects;

public class ClassloaderInContextCredentialStore implements ManagedCredentialStore {
   private final ClassLoader storeClassLoader;
   private final CredentialStore store;

   public ClassloaderInContextCredentialStore(CredentialStoreDefinition definition, CredentialStore store) {
      Utils.checkNotNull(definition, "definition");
      Utils.checkNotNull(store, "store");
      this.storeClassLoader = definition.getStageLibraryDefinition().getClassLoader();
      this.store = store;
   }

   public List init(CredentialStore.Context context) {
      return (List)LambdaUtil.withClassLoader(this.storeClassLoader, () -> {
         return this.store.init(context);
      });
   }

   public CredentialValue get(String group, String name, String credentialStoreOptions) throws StageException {
      return (CredentialValue)LambdaUtil.withClassLoader(this.storeClassLoader, StageException.class, () -> {
         return this.store.get(group, name, credentialStoreOptions);
      });
   }

   public void store(List groups, String name, String credentialValue) throws StageException {
      CredentialStoresTask.checkManagedState(this.store);
      LambdaUtil.withClassLoader(this.storeClassLoader, StageException.class, () -> {
         ((ManagedCredentialStore)this.store).store(groups, name, credentialValue);
         return null;
      });
   }

   public void delete(String name) throws StageException {
      CredentialStoresTask.checkManagedState(this.store);
      LambdaUtil.withClassLoader(this.storeClassLoader, StageException.class, () -> {
         ((ManagedCredentialStore)this.store).delete(name);
         return null;
      });
   }

   public List getNames() throws StageException {
      CredentialStoresTask.checkManagedState(this.store);
      ClassLoader var10000 = this.storeClassLoader;
      ManagedCredentialStore var10002 = (ManagedCredentialStore)this.store;
      Objects.requireNonNull(var10002);
      return (List)LambdaUtil.withClassLoader(var10000, StageException.class, var10002::getNames);
   }

   public void destroy() {
      LambdaUtil.withClassLoader(this.storeClassLoader, () -> {
         this.store.destroy();
         return null;
      });
   }
}
