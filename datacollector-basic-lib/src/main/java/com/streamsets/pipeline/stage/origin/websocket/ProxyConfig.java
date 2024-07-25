package com.streamsets.pipeline.stage.origin.websocket;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
public class ProxyConfig {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Use Proxy",
      type = Type.BOOLEAN,
      description = "Connect to Websocket via a proxy server.",
      defaultValue = "false",
      displayPosition = 10,
      group = "ADVANCED"
   )
   public boolean useProxy = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Hostname",
      type = Type.STRING,
      description = "Proxy Server Hostname",
      defaultValue = "",
      displayPosition = 20,
      group = "ADVANCED",
      dependsOn = "useProxy",
      triggeredByValue = {"true"}
   )
   public String proxyHostname = "";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Port",
      type = Type.NUMBER,
      description = "Proxy Server Port",
      defaultValue = "443",
      displayPosition = 30,
      group = "ADVANCED",
      dependsOn = "useProxy",
      triggeredByValue = {"true"}
   )
   public int proxyPort = 443;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Requires Credentials",
      type = Type.BOOLEAN,
      description = "Enable if you need to supply a username/password to connect via the proxy server.",
      defaultValue = "false",
      displayPosition = 40,
      group = "ADVANCED",
      dependsOn = "useProxy",
      triggeredByValue = {"true"}
   )
   public boolean useProxyCredentials = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Username",
      type = Type.CREDENTIAL,
      description = "Username for the proxy server.",
      displayPosition = 60,
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "useProxy",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useProxyCredentials",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue proxyUsername = () -> {
      return "";
   };
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Proxy Password",
      type = Type.CREDENTIAL,
      description = "Password for the proxy server.",
      displayPosition = 70,
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "useProxy",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useProxyCredentials",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue proxyPassword = () -> {
      return "";
   };
}
