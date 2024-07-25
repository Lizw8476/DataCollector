package com.streamsets.datacollector.http;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.util.Set;
import org.eclipse.jetty.security.AbstractLoginService;
import org.eclipse.jetty.security.PropertyUserStore;
import org.eclipse.jetty.security.UserStore;
import org.eclipse.jetty.server.UserIdentity;
import org.eclipse.jetty.util.log.Log;
import org.eclipse.jetty.util.log.Logger;
import org.eclipse.jetty.util.resource.Resource;

public class SdcHashLoginService extends AbstractLoginService {
   private static final Logger LOG = Log.getLogger(SdcHashLoginService.class);
   private static final String EMAIL_PREFIX = "email:";
   private static final String GROUP_PREFIX = "group:";
   private String _config;
   private boolean hotReload = true;
   private UserStore _userStore;
   private boolean _userStoreAutoCreate = false;

   public SdcHashLoginService() {
   }

   public SdcHashLoginService(String name) {
      this.setName(name);
   }

   public SdcHashLoginService(String name, String config) {
      this.setName(name);
      this.setConfig(config);
   }

   public String getConfig() {
      return this._config;
   }

   /** @deprecated */
   @Deprecated
   public Resource getConfigResource() {
      return null;
   }

   public void setConfig(String config) {
      this._config = config;
   }

   public boolean isHotReload() {
      return this.hotReload;
   }

   public void setHotReload(boolean enable) {
      if (this.isRunning()) {
         throw new IllegalStateException("Cannot set hot reload while user store is running");
      } else {
         this.hotReload = enable;
      }
   }

   public void setUserStore(UserStore userStore) {
      Utils.checkArgument(userStore instanceof PropertyUserStore, "Only PropertyUserStore is supported.");
      this._userStore = userStore;
   }

   protected String[] loadRoleInfo(AbstractLoginService.UserPrincipal user) {
      UserIdentity id = this._userStore.getUserIdentity(user.getName());
      if (id == null) {
         return null;
      } else {
         Set<RolePrincipal> roles = id.getSubject().getPrincipals(AbstractLoginService.RolePrincipal.class);
         return roles == null ? null : (String[])roles.stream().map(AbstractLoginService.RolePrincipal::getName).filter((role) -> {
            return !role.startsWith("email:");
         }).filter((role) -> {
            return !role.startsWith("group:");
         }).toArray((x$0) -> {
            return new String[x$0];
         });
      }
   }

   protected AbstractLoginService.UserPrincipal loadUserInfo(String userName) {
      UserIdentity id = this._userStore.getUserIdentity(userName);
      return id != null ? (AbstractLoginService.UserPrincipal)id.getUserPrincipal() : null;
   }

   protected void doStart() throws Exception {
      super.doStart();
      if (this._userStore == null) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("doStart: Starting new PropertyUserStore. PropertiesFile: " + this._config + " hotReload: " + this.hotReload, new Object[0]);
         }

         PropertyUserStore propertyUserStore = new PropertyUserStore();
         propertyUserStore.setHotReload(this.hotReload);
         propertyUserStore.setConfigPath(this._config);
         propertyUserStore.start();
         this._userStore = propertyUserStore;
         this._userStoreAutoCreate = true;
      }

   }

   protected void doStop() throws Exception {
      super.doStop();
      if (this._userStore != null && this._userStoreAutoCreate) {
         this._userStore.stop();
      }

      this._userStore = null;
   }

   public UserIdentity getUserIdentity(String name) {
      return this._userStore.getUserIdentity(name);
   }

   public Resource getResolvedConfigResource() throws IOException {
      return ((PropertyUserStore)this._userStore).getConfigResource();
   }
}
