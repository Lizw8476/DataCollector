package com.streamsets.pipeline.stage.config.elasticsearch;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnection;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.http.HttpHost;

public abstract class ElasticsearchConfig {
   public static final int ELASTIC_SEARCH_8 = 8;
   private static final String CONNECTION_CONFIG_NAME = "connection";
   public static final String SERVER_URL_CONFIG_PATH = "connection.serverUrl";
   public static final String PORT_CONFIG_PATH = "connection.port";
   public static final String USE_SECURITY_CONFIG_PATH = "connection.useSecurity";
   private static final String SECURITY_CONFIG_PATH = "connection.securityConfig";
   public static final String ENDPOINT_CONFIG_PATH = "connection.securityConfig.endpoint";
   public static final String SECURITY_USER_CONFIG_PATH = "connection.securityConfig.securityUser";
   public static final String SECURITY_PASSWORD_CONFIG_PATH = "connection.securityConfig.securityPassword";
   public static final String ACCESS_KEY_ID_CONFIG_PATH = "connection.securityConfig.awsAccessKeyId";
   public static final String SSL_TRUSTSTORE_PASSWORD_CONFIG_PATH = "connection.securityConfig.sslTrustStorePassword";
   public static final String SSL_TRUSTSTORE_PATH_CONFIG_PATH = "connection.securityConfig.sslTrustStorePath";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ELASTICSEARCH",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ElasticsearchConnection connection = new ElasticsearchConnection();
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Additional HTTP Params",
      description = "Additional HTTP Params.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public Map params = new HashMap();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Detect Additional Nodes in Cluster",
      defaultValue = "false",
      description = "Select to automatically discover additional Elasticsearch nodes in the cluster. Do not use if the Data Collector is on a different network from the cluster.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean clientSniff = false;

   public String createHostsString() {
      return (String)this.connection.getServerURL().stream().map(HttpHost::create).map(HttpHost::toHostString).collect(Collectors.joining(","));
   }
}
