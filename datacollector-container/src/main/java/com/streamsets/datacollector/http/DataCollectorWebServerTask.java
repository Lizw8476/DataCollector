package com.streamsets.datacollector.http;

import com.google.common.collect.ImmutableBiMap;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.util.Configuration;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import org.eclipse.jetty.security.LoginService;

public class DataCollectorWebServerTask extends WebServerTask {
   private BuildInfo buildInfo;
   private Configuration conf;
   private UserGroupManager userGroupManager;

   @Inject
   public DataCollectorWebServerTask(BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration conf, Activation activation,
                                     Set<ContextConfigurator> contextConfigurators,
                                     Set<WebAppProvider> webAppProviders, UserGroupManager userGroupManager) {
      super(buildInfo, runtimeInfo, conf, activation, contextConfigurators, webAppProviders);
      this.buildInfo = buildInfo;
      this.conf = conf;
      this.userGroupManager = userGroupManager;
   }

   protected String getAppAuthToken(Configuration appConfiguration) {
      return this.getRuntimeInfo().getAppAuthToken();
   }

   protected String getComponentId(Configuration appConfiguration) {
      return this.getRuntimeInfo().getId();
   }

   protected Map getRegistrationAttributes() {
      return ImmutableBiMap.builder().putAll(super.getRegistrationAttributes()).put("sdcJavaVersion", System.getProperty("java.runtime.version")).put("sdcVersion", this.buildInfo.getVersion()).put("sdcBuildDate", this.buildInfo.getBuiltDate()).put("sdcRepoSha", this.buildInfo.getBuiltRepoSha()).build();
   }

   protected boolean isDisconnectedSSOModeEnabled() {
      return true;
   }

   protected LoginService getLoginService(Configuration conf, String mode) {
      LoginService loginService = super.getLoginService(conf, mode);
      String loginModule = this.conf.get("http.authentication.login.module", "file");
      if (loginModule.equals("file")) {
         this.userGroupManager.setLoginService(loginService);
      } else if (loginModule.equals("ldap")) {
         this.userGroupManager.setRoleMapping(this.roleMapping);
      }

      return loginService;
   }
}
