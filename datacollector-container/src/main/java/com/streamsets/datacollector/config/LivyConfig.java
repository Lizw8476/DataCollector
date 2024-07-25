package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class LivyConfig {
   public String baseUrl;
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Livy Endpoint",
      description = "URL to connect to the Livy Server",
      defaultValue = "https://localhost:30443/gateway/default/livy/v1/",
      group = "CLUSTER",
      displayPosition = 105,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"SQL_SERVER_BIG_DATA_CLUSTER"}
)}
   )
   public String baseUrlBDC = "https://localhost:30443/gateway/default/livy/v1/";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Livy Endpoint",
      description = "URL to connect to the Livy Server",
      defaultValue = "https://localhost/livy/",
      group = "CLUSTER",
      displayPosition = 105,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"AZURE_HD_INSIGHT"}
)}
   )
   public String baseUrlHD = "https://localhost/livy/";
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Username",
      description = "Livy user name",
      displayPosition = 107,
      group = "CLUSTER",
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"SQL_SERVER_BIG_DATA_CLUSTER", "AZURE_HD_INSIGHT"}
)}
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Password for the account",
      displayPosition = 108,
      group = "CLUSTER",
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"SQL_SERVER_BIG_DATA_CLUSTER", "AZURE_HD_INSIGHT"}
)}
   )
   public CredentialValue password = () -> {
      return "";
   };

   public void init(ClusterConfig clusterConfig) {
      if (clusterConfig.clusterType.equals(SparkClusterType.AZURE_HD_INSIGHT)) {
         this.baseUrl = this.baseUrlHD;
      } else if (clusterConfig.clusterType.equals(SparkClusterType.SQL_SERVER_BIG_DATA_CLUSTER)) {
         this.baseUrl = this.baseUrlBDC;
      }

   }
}
