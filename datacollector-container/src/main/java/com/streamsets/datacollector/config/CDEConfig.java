package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class CDEConfig {
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Jobs API URL",
      description = "Jobs API URL for the CDE virtual cluster",
      group = "CLUSTER",
      displayPosition = 105,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"CDE"}
)}
   )
   public String apiUrl = "";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Job Resource",
      description = "Resource used to stage Transformer libraries and files used by the job",
      group = "CLUSTER",
      displayPosition = 110,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"CDE"}
)}
   )
   public String resource = "";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Resource File Prefix",
      description = "Prefix added to pipeline resource files",
      group = "CLUSTER",
      defaultValue = "streamsets",
      displayPosition = 115,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"CDE"}
)}
   )
   public String resourceFilePrefix = "streamsets";
   @ConfigDef(
      type = Type.STRING,
      required = true,
      label = "Authentication API URL",
      description = "Authentication API URL for the CDE virtual cluster",
      group = "CLUSTER",
      displayPosition = 115,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"CDE"}
)}
   )
   public String authTokenUrl;
   @ConfigDef(
      type = Type.CREDENTIAL,
      required = true,
      label = "Workload User",
      description = "CDP workload user",
      group = "CLUSTER",
      displayPosition = 120,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"CDE"}
)}
   )
   public CredentialValue workloadUser;
   @ConfigDef(
      type = Type.CREDENTIAL,
      required = true,
      label = "Workload Password",
      description = "CDP workload password",
      group = "CLUSTER",
      displayPosition = 125,
      dependencies = {@Dependency(
   configName = "^clusterConfig.clusterType",
   triggeredByValues = {"CDE"}
)}
   )
   public CredentialValue workloadPassword;
}
