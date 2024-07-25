package com.streamsets.pipeline.stage.bigquery.enterprise.configuration;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Groups;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

public class BigQueryProxyConfig {
   private String proxyHost;
   private int proxyPort;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable Proxy",
      description = "Enables connecting to Google BigQuery through a proxy server",
      group = "#0",
      displayPosition = 230
   )
   public boolean enableProxy;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "http://host:port",
      label = "Proxy URL",
      description = "Proxy server URL, such as http://host:port",
      displayPosition = 240,
      group = "#0",
      dependsOn = "enableProxy",
      triggeredByValue = {"true"}
   )
   public String proxyAddress;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Proxy Username",
      description = "Username to authenticate the proxy server, if needed",
      displayPosition = 250,
      group = "#0",
      dependsOn = "enableProxy",
      triggeredByValue = {"true"}
   )
   public String proxyUsername;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Proxy Password",
      description = "Specify the password to authenticate to the proxy server, if needed",
      displayPosition = 260,
      group = "#0",
      dependsOn = "enableProxy",
      triggeredByValue = {"true"}
   )
   public CredentialValue proxyPassword;

   public boolean isEnableProxy() {
      return this.enableProxy;
   }

   public String getAddress() {
      return this.proxyAddress;
   }

   public String getHost() {
      return this.proxyHost;
   }

   public int getPort() {
      return this.proxyPort;
   }

   public String getUsername() {
      return this.proxyUsername;
   }

   public CredentialValue getPassword() {
      return this.proxyPassword;
   }

   public void init(Stage.Context context, List issues) {
      try {
         URL proxyURL = new URL(this.proxyAddress);
         this.proxyHost = proxyURL.getHost();
         this.proxyPort = proxyURL.getPort();
      } catch (MalformedURLException var4) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), this.proxyAddress, Errors.GOOGLE_BIGQUERY_55, new Object[]{var4}));
      }

   }
}
