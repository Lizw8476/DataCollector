package com.streamsets.datacollector.credential;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.security.GroupsInScope;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.credential.ManagedCredentialStore;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class GroupEnforcerCredentialStore implements ManagedCredentialStore {
   private String storeId;
   private final CredentialStore store;
   private boolean usePortableGroups;
   private boolean enforceEntryGroup;

   public GroupEnforcerCredentialStore(CredentialStore store, boolean usePortableGroups) {
      Utils.checkNotNull(store, "credentialStore");
      this.store = store;
      this.usePortableGroups = usePortableGroups;
   }

   public List init(CredentialStore.Context context) {
      this.storeId = context.getId();
      this.enforceEntryGroup = Boolean.parseBoolean(context.getConfig("enforceEntryGroup"));
      return this.store.init(context);
   }

   public CredentialValue get(String group, String name, String credentialStoreOptions) throws StageException {
      Preconditions.checkNotNull(group, "group cannot be NULL");
      Preconditions.checkNotNull(name, "name cannot be NULL");
      if (this.usePortableGroups) {
         group = (String) GroupsInScope.getPortableGroup(group);
      }

      if (GroupsInScope.getUserInScope().name != null) {
         if (!GroupsInScope.isUserGroupInScope(group, this.usePortableGroups)) {
            throw new StageException(Errors.CREDENTIAL_STORE_001, new Object[]{this.storeId, group, name});
         }

         if (this.enforceEntryGroup && !this.hasGroupAccess(group, name, credentialStoreOptions)) {
            throw new StageException(Errors.CREDENTIAL_STORE_002, new Object[]{group, name, this.storeId});
         }
      }

      return this.store.get(group, name, credentialStoreOptions);
   }

   public void store(List groups, String name, String credentialValue) throws StageException {
      CredentialStoresTask.checkManagedState(this.store);
      Preconditions.checkNotNull(name, "name cannot be NULL");
      ((ManagedCredentialStore)this.store).store(groups, name, credentialValue);
   }

   public void delete(String name) throws StageException {
      CredentialStoresTask.checkManagedState(this.store);
      Preconditions.checkNotNull(name, "name cannot be NULL");
      ((ManagedCredentialStore)this.store).delete(name);
   }

   public List getNames() throws StageException {
      CredentialStoresTask.checkManagedState(this.store);
      return ((ManagedCredentialStore)this.store).getNames();
   }

   public void destroy() {
      this.store.destroy();
   }

   boolean hasGroupAccess(String group, String name, String credentialStoreOptions) {
      String groupName = this.store.getGroupsSecretName(name);

      CredentialValue entryGroups;
      try {
         entryGroups = this.store.get(group, groupName, credentialStoreOptions);
      } catch (StageException var8) {
         throw new StageException(Errors.CREDENTIAL_STORE_003, new Object[]{name, this.storeId});
      }

      if (entryGroups != null && entryGroups.get() != null) {
         Function normalizeGroupName = this.usePortableGroups ? GroupsInScope::getPortableGroup : Function.identity();
         Set entryGroupSet = (Set)Arrays.stream(entryGroups.get().split(",")).map(String::trim).filter((s) -> {
            return !s.isEmpty();
         }).map(normalizeGroupName).collect(Collectors.toSet());
         return entryGroupSet.contains(group);
      } else {
         throw new StageException(Errors.CREDENTIAL_STORE_003, new Object[]{name, this.storeId});
      }
   }
}
