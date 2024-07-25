package com.streamsets.pipeline.lib.orchestrator.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.HttpProxyConfigBean;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Orchestrator",
   type = "STREAMSETS_ORCHESTRATOR",
   description = "Connects to Control Hub",
   version = 1,
   upgraderDef = "upgrader/OrchestratorConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(OrchestratorConnectionGroups.class)
public class OrchestratorConnection {
   private static final Logger LOG = LoggerFactory.getLogger(OrchestratorConnection.class);
   public static final String TYPE = "STREAMSETS_ORCHESTRATOR";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "https://cloud.streamsets.com",
      label = "Control Hub URL",
      description = "URL to Control Hub or a Control Hub API",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String baseUrl = "https://cloud.streamsets.com";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Authentication Type",
      defaultValue = "API_USER_CREDENTIALS",
      displayPosition = 20,
      group = "#1"
   )
   @ValueChooserModel(AuthenticationTypeChooserValues.class)
   public AuthenticationType authenticationType;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "User Name",
      description = "Control Hub User Name",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "authenticationType",
   triggeredByValues = {"USER_PASSWORD"}
)}
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Control Hub Password",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "authenticationType",
   triggeredByValues = {"USER_PASSWORD"}
)}
   )
   public CredentialValue password;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Auth ID",
      description = "Control Hub User Auth ID",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "authenticationType",
   triggeredByValues = {"API_USER_CREDENTIALS"}
)}
   )
   public CredentialValue componentId;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Control Hub User Auth Token",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "#1",
      dependencies = {@Dependency(
   configName = "authenticationType",
   triggeredByValues = {"API_USER_CREDENTIALS"}
)}
   )
   public CredentialValue authToken;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Proxy",
      description = "Use an HTTP proxy to connect to the Control Hub API",
      defaultValue = "false",
      displayPosition = 160,
      displayMode = DisplayMode.BASIC,
      group = "#2"
   )
   public boolean useProxy;
   @ConfigDefBean(
      groups = {"#3"}
   )
   public HttpProxyConfigBean proxy;
   @ConfigDefBean(
      groups = {"#4"}
   )
   public TlsConfigBean tlsConfig;

   public OrchestratorConnection() {
      this.authenticationType = AuthenticationType.API_USER_CREDENTIALS;
      this.username = () -> {
         return "";
      };
      this.password = () -> {
         return "";
      };
      this.componentId = () -> {
         return "";
      };
      this.authToken = () -> {
         return "";
      };
      this.useProxy = false;
      this.proxy = new HttpProxyConfigBean();
      this.tlsConfig = new TlsConfigBean();
   }

   public void init(Stage.Context context, String groupName, String prefix, List issues) {
      if (this.useProxy && !StringUtils.isEmpty(this.proxy.uri)) {
         try {
            (new URI(this.proxy.uri)).toURL();
         } catch (MalformedURLException | URISyntaxException var6) {
            LOG.error("Invalid URL: " + this.proxy.uri, var6);
            issues.add(context.createConfigIssue(groupName, prefix + "proxy.uri", Errors.HTTP_13, new Object[]{var6.toString()}));
         }
      }

   }
}
