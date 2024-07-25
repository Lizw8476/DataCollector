package com.streamsets.pipeline.stage.lib.aws;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
public class ProxyConfig {
   @ConfigDef(
      required = true,
      label = "Connection Timeout",
      type = Type.NUMBER,
      defaultValue = "10",
      description = "Set connection timeout (in seconds)",
      displayPosition = 4995,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      min = 1L
   )
   public Integer connectionTimeout = 10;
   @ConfigDef(
      required = true,
      label = "Socket Timeout",
      type = Type.NUMBER,
      defaultValue = "50",
      description = "Set socket timeout (in seconds) for read and write operations. ",
      displayPosition = 4997,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 1L
   )
   public Integer socketTimeout = 50;
   @ConfigDef(
      required = true,
      label = "Retry Count",
      type = Type.NUMBER,
      defaultValue = "3",
      description = "Sets the maximum number of retry attempts for failed retry-able requests (ex: 5xx error).",
      displayPosition = 4999,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 0L
   )
   public Integer retryCount = 3;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Proxy",
      description = "Whether or not to connect to AWS through a proxy",
      defaultValue = "false",
      displayPosition = 5000,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean useProxy;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Proxy Host",
      description = "Optional proxy host the client will connect through",
      displayPosition = 5010,
      dependsOn = "useProxy",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String proxyHost;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      label = "Proxy Port",
      description = "Optional proxy port the client will connect through",
      displayPosition = 5020,
      dependsOn = "useProxy",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int proxyPort;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Proxy User",
      description = "Optional proxy user name to use if connecting through a proxy",
      displayPosition = 5030,
      dependsOn = "useProxy",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue proxyUser;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Proxy Password",
      description = "Optional proxy password to use when connecting through a proxy",
      displayPosition = 5040,
      dependsOn = "useProxy",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue proxyPassword;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Proxy Domain",
      description = "Optional domain name for the proxy server",
      displayPosition = 5050,
      dependsOn = "useProxy",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String proxyDomain;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Proxy Workstation",
      description = "Optional workstation for the proxy server",
      displayPosition = 5060,
      dependsOn = "useProxy",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String proxyWorkstation;
}
