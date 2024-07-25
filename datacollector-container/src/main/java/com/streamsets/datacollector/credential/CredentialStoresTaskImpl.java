package com.streamsets.datacollector.credential;

import com.google.common.base.Splitter;
import com.google.common.base.Strings;
import com.streamsets.datacollector.config.CredentialStoreDefinition;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.ManagedCredentialStore;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CredentialStoresTaskImpl extends AbstractTask implements CredentialStoresTask {
   private static final Logger LOG = LoggerFactory.getLogger(CredentialStoresTaskImpl.class);
   static final String VAULT_CREDENTIAL_STORE_KEY = "com.streamsets.datacollector.vaultELs.credentialStore";
   static final String MANAGED_DEFAULT_CREDENTIAL_STORE_CONFIG_DEFAULT = "false";
   static final String CREDENTIAL_STORES_USE_PORTABLE_GROUPS_KEY = "credentialStores.usePortableGroups";
   static final boolean CREDENTIAL_STORES_USE_PORTABLE_GROUPS_CONFIG_DEFAULT = false;
   private final RuntimeInfo runtimeInfo;
   private final Configuration configuration;
   protected final StageLibraryTask stageLibraryTask;
   private final Map<String, CredentialStore> stores;
   private final EventListenerManager eventListenerManager;
   private final List<CredentialStoreDefinition> credentialStoreDefinitions;

   @Inject
   public CredentialStoresTaskImpl(RuntimeInfo runtimeInfo, Configuration configuration, StageLibraryTask stageLibraryTask, EventListenerManager eventListenerManager) {
      super("CredentialStoresTask");
      this.runtimeInfo = runtimeInfo;
      this.configuration = configuration;
      this.stageLibraryTask = stageLibraryTask;
      this.stores = new HashMap();
      this.credentialStoreDefinitions = new ArrayList();
      this.eventListenerManager = eventListenerManager;
   }

   Map getStores() {
      return this.stores;
   }

   public ManagedCredentialStore getDefaultManagedCredentialStore() {
      String defaultCredentialStore = this.configuration.get("auto.managed.default.credentialStores", null);
      return !Strings.isNullOrEmpty(defaultCredentialStore) ? (ManagedCredentialStore)this.stores.entrySet().stream().filter((s) -> {
         return ((String)s.getKey()).equals(defaultCredentialStore);
      }).map((s) -> {
         return (ManagedCredentialStore)s.getValue();
      }).findFirst().orElse(null) : null;
   }

   public List getConfiguredStoreDefinititions() {
      return Collections.unmodifiableList(this.credentialStoreDefinitions);
   }

   protected void initTask() {
      super.initTask();
      List issues = this.loadAndInitStores();
      if (!issues.isEmpty()) {
         throw new RuntimeException("Could not initialize credential stores: " + issues);
      } else {
         CredentialEL.setCredentialStores(this.getStores());
         String vaultELcredentialStoreId = this.configuration.get("vaultEL.credentialStore.id", null);
         if (vaultELcredentialStoreId != null) {
            CredentialStore store = (CredentialStore)this.getStores().get(vaultELcredentialStoreId);
            if (store == null) {
               throw new RuntimeException(Utils.format("Vault EL functions CredentialStore '{}' is not defined", new Object[]{vaultELcredentialStoreId}));
            }

            DataCollectorServices.instance().put("com.streamsets.datacollector.vaultELs.credentialStore", store);
            LOG.warn("Vault EL functions are deprecated. CredentialStore '{}' registered as vault EL functions implementation", vaultELcredentialStoreId);
         }

         String defaultCredentialStore = this.configuration.get("auto.managed.default.credentialStores", null);
         if (!Strings.isNullOrEmpty(defaultCredentialStore)) {
            boolean doesManagedCredentialStorePresent = this.getStores().containsKey(defaultCredentialStore);
            if (!doesManagedCredentialStorePresent) {
               LOG.error("Default Managed Credential Store {} not present in the list of Credential Stores defined", defaultCredentialStore);
               throw new RuntimeException(Utils.format("Default Managed Credential Store {} not present in the list of Credential Stores defined", new Object[]{defaultCredentialStore}));
            }

            Optional.ofNullable(this.getDefaultManagedCredentialStore()).ifPresent((m) -> {
               this.eventListenerManager.addStateEventListener(new PipelineCredentialCleaner(m));
            });
         }

      }
   }

   protected void stopTask() {
      Iterator var1 = this.getStores().entrySet().iterator();

      while(var1.hasNext()) {
         Map.Entry entry = (Map.Entry)var1.next();
         LOG.debug("Destroying CredentialStore '{}'", entry.getKey());

         try {
            ((CredentialStore)entry.getValue()).destroy();
         } catch (Exception var4) {
            LOG.warn("Error destroying CredentialStore '{}': ", entry.getKey(), var4);
         }
      }

      super.stopTask();
   }

   protected Map getDefs() {
      Map defs = new HashMap();
      Iterator var2 = this.stageLibraryTask.getCredentialStoreDefinitions().iterator();

      while(var2.hasNext()) {
         CredentialStoreDefinition def = (CredentialStoreDefinition)var2.next();
         defs.put(def.getStageLibraryDefinition().getName() + "::" + def.getName(), def);
      }

      return defs;
   }

   protected CredentialStoreDefinition getDef(Map defs, String defName) {
      return (CredentialStoreDefinition)defs.get(defName);
   }

   protected List loadAndInitStores() {
      List issues = new ArrayList();
      Map defs = this.getDefs();
      boolean usePortableGroups = this.configuration.get("credentialStores.usePortableGroups", false);
      String storeIds = this.configuration.get("credentialStores", "");
      Iterator var5 = Splitter.on(",").omitEmptyStrings().trimResults().split(storeIds).iterator();

      while(var5.hasNext()) {
         String storeId = (String)var5.next();
         LOG.debug("Initializing CredentialStore '{}'", storeId);
         String storeConfigPrefix = "credentialStore." + storeId + ".";
         Configuration storeDefConfig = this.configuration.getSubSetConfiguration(storeConfigPrefix);
         String defName = storeDefConfig.get(storeConfigPrefix + "def", null);
         if (defName == null) {
            throw new RuntimeException(Utils.format("Missing CredentialStore configuration '{}'", new Object[]{storeConfigPrefix + ".def"}));
         }

         CredentialStoreDefinition storeDef = this.getDef(defs, defName);
         if (storeDef == null) {
            throw new RuntimeException(Utils.format("Missing CredentialStore definition '{}'", new Object[]{defName}));
         }

         Configuration storeConfig = storeDefConfig.getSubSetConfiguration(storeConfigPrefix + "config.");
         CredentialStore.Context context = this.createContext(storeId, storeConfig);

         try {
            CredentialStore store = (CredentialStore)storeDef.getStoreClass().newInstance();
            store = new GroupEnforcerCredentialStore(store, usePortableGroups);
            store = new ClassloaderInContextCredentialStore(storeDef, store);
            issues.addAll(store.init(context));
            this.getStores().put(storeId, store);
            this.credentialStoreDefinitions.add(storeDef);
         } catch (Exception var14) {
            issues.add(context.createConfigIssue(Errors.CREDENTIAL_STORE_000, new Object[]{var14}));
         }
      }

      return issues;
   }

   protected CredentialStore.Context createContext(final String storeId, final Configuration storeConfig) {
      return new CredentialStore.Context() {
         public String getId() {
            return storeId;
         }

         public CredentialStore.ConfigIssue createConfigIssue(final ErrorCode errorCode, final Object... args) {
            return new CredentialStore.ConfigIssue() {
               public String toString() {
                  return Utils.format("{} - Store ID '{}', ", new Object[]{errorCode.toString(), Utils.format(errorCode.getMessage(), args)});
               }
            };
         }

         public String getConfig(String configName) {
            return storeConfig.get("credentialStore." + storeId + ".config." + configName, null);
         }

         public String getStreamSetsConfigDir() {
            return CredentialStoresTaskImpl.this.runtimeInfo.getConfigDir();
         }
      };
   }
}
