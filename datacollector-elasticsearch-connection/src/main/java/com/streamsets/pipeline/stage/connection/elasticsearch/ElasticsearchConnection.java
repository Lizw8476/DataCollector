package com.streamsets.pipeline.stage.connection.elasticsearch;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Elasticsearch",
   type = "STREAMSETS_ELASTICSEARCH",
   description = "Elasticsearch connector",
   version = 1,
   upgraderDef = "upgrader/ElasticsearchConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(ElasticsearchConnectionGroups.class)
public class ElasticsearchConnection {
   public static final String TYPE = "STREAMSETS_ELASTICSEARCH";
   public static final String SERVER_URL_CONFIG_NAME = "serverUrl";
   public static final String PORT_CONFIG_NAME = "port";
   public static final String SECURITY_CONFIG_CONFIG_NAME = "securityConfig";
   public static final String USE_SECURITY_CONFIG_NAME = "useSecurity";
   @ConfigDefBean(
      groups = {"#1"}
   )
   public SecurityConfig securityConfig = new SecurityConfig();
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "HTTP URLs",
      defaultValue = "http://localhost",
      description = "Elasticserarch HTTP/HTTPS Endpoint.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String serverUrl;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "HTTP Port",
      defaultValue = "9200",
      description = "Port number for Elasticsearch server. Default is 9200 for http and 443 for https",
      displayPosition = 11,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String port = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Security",
      defaultValue = "true",
      description = "Use Security",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean useSecurity = true;

   public List getServerURL() {
      int parsedPort = this.parsePort();
      return (List)Arrays.stream(this.serverUrl.split(",", -1)).map((url) -> {
         String result = !url.matches(".+:\\d+$") && parsedPort != 0 ? url + ":" + this.port : url;
         result = (!result.matches("^https?:.+") && this.useSecurity && this.securityConfig.enableSSL ? "https://" : "") + result;
         return result;
      }).collect(Collectors.toList());
   }

   private int parsePort() {
      int parsedPort = 0;
      if (!this.port.trim().isEmpty()) {
         try {
            parsedPort = Integer.parseInt(this.port);
         } catch (NumberFormatException var3) {
         }
      }

      return parsedPort;
   }
}
