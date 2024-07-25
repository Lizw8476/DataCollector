package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.ArrayList;
import java.util.List;

public class DatabricksConfig {
   public static final String DEFAULT_CLUSTER_CONFIG = "{\n    \"num_workers\": 8,\n    \"spark_version\": \"5.3.x-scala2.11\",\n    \"node_type_id\": \"i3.xlarge\"\n}";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "URL to connect to Databricks",
      group = "CLUSTER",
      displayPosition = 105,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
)}
   )
   public String baseUrl = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Credential Type",
      defaultValue = "TOKEN",
      description = "Type of credential to use to connect to Databricks",
      displayPosition = 106,
      group = "CLUSTER",
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
)}
   )
   @ValueChooserModel(CredentialTypeChooserValues.class)
   public CredentialType credentialType;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      description = "Databricks user name",
      displayPosition = 107,
      group = "CLUSTER",
      dependsOn = "credentialType",
      triggeredByValue = {"PASSWORD"},
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
)}
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Password for the account",
      displayPosition = 108,
      group = "CLUSTER",
      dependsOn = "credentialType",
      triggeredByValue = {"PASSWORD"},
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
)}
   )
   public CredentialValue password;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Token",
      description = "Personal access token for the account",
      displayPosition = 109,
      group = "CLUSTER",
      dependsOn = "credentialType",
      triggeredByValue = {"TOKEN"},
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
)}
   )
   public CredentialValue token;
   @ConfigDef(
      required = true,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Provision a New Cluster",
      description = "Provisions a new cluster when the pipeline starts",
      group = "CLUSTER",
      displayPosition = 110,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
)}
   )
   public boolean provisionNewCluster;
   @ConfigDef(
      required = true,
      label = "Init Scripts",
      description = "Databricks cluster-scoped init scripts to use",
      type = Type.MODEL,
      defaultValue = "[]",
      displayPosition = 111,
      group = "CLUSTER",
      dependsOn = "provisionNewCluster",
      triggeredByValue = {"true"}
   )
   @ListBeanModel
   public List<String> initScriptsContents;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Cluster ID",
      group = "CLUSTER",
      displayPosition = 112,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
), @Dependency(
   configName = "provisionNewCluster",
   triggeredByValues = {"false"}
)}
   )
   public String clusterId;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Cluster Configuration",
      description = "Configuration for the Databricks cluster",
      defaultValue = "{\n    \"num_workers\": 8,\n    \"spark_version\": \"5.3.x-scala2.11\",\n    \"node_type_id\": \"i3.xlarge\"\n}",
      group = "CLUSTER",
      displayPosition = 113,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
), @Dependency(
   configName = "provisionNewCluster",
   triggeredByValues = {"true"}
)}
   )
   public String clusterConfig;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "FALSE",
      label = "Terminate Cluster",
      description = "Terminates the cluster when the pipeline stops",
      group = "CLUSTER",
      displayPosition = 114,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"DATABRICKS"}
), @Dependency(
   configName = "provisionNewCluster",
   triggeredByValues = {"true"}
)}
   )
   public boolean terminateCluster;

   public DatabricksConfig() {
      this.credentialType = CredentialType.TOKEN;
      this.username = () -> {
         return "";
      };
      this.password = () -> {
         return "";
      };
      this.token = () -> {
         return "";
      };
      this.provisionNewCluster = true;
      this.initScriptsContents = new ArrayList();
      this.clusterId = "";
      this.clusterConfig = "{\n    \"num_workers\": 8,\n    \"spark_version\": \"5.3.x-scala2.11\",\n    \"node_type_id\": \"i3.xlarge\"\n}";
   }
}
