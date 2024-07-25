package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.ConfigDef.Upload;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class ClusterConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Cluster Manager Type",
      description = "Type of cluster manager used by the Spark cluster",
      group = "CLUSTER",
      defaultValue = "LOCAL",
      displayPosition = -1000,
      dependencies = {@Dependency(
   configName = "^executionMode",
   triggeredByValues = {"BATCH", "STREAMING"}
)}
   )
   @ValueChooserModel(SparkClusterTypeChooserValues.class)
   public SparkClusterType clusterType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Master URL",
      description = "Master URL to connect to Spark",
      group = "CLUSTER",
      defaultValue = "local[*]",
      displayPosition = 102,
      dependsOn = "clusterType",
      triggeredByValue = {"LOCAL", "STANDALONE_SPARK_CLUSTER"}
   )
   public String sparkMasterUrl;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Deployment Mode",
      description = "Mode used to launch the Spark driver process",
      group = "CLUSTER",
      defaultValue = "CLIENT",
      displayPosition = 103,
      dependsOn = "clusterType",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"YARN", "STANDALONE_SPARK_CLUSTER", "KUBERNETES"}
   )
   @ValueChooserModel(SparkDeployModeChooserValues.class)
   public SparkDeployMode deployMode;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Hadoop User Name",
      description = "Name of the Hadoop user that StreamSets impersonates",
      group = "CLUSTER",
      defaultValue = "",
      displayPosition = 104,
      dependsOn = "clusterType",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"YARN"}
   )
   public String hadoopUserName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Application Name",
      description = "Name of the launched Spark application",
      group = "CLUSTER",
      defaultValue = "${pipeline:title()}",
      displayPosition = 105,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "^executionMode",
   triggeredByValues = {"BATCH", "STREAMING"}
)}
   )
   public String sparkAppName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Staging Directory",
      description = "Staging directory on the remote system for storing Transformer resources",
      group = "CLUSTER",
      defaultValue = "/streamsets",
      displayPosition = 106,
      dependsOn = "clusterType",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"DATABRICKS", "SQL_SERVER_BIG_DATA_CLUSTER", "AZURE_HD_INSIGHT", "EMR", "EMR_SERVERLESS"}
   )
   public String stagingDir;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use YARN Kerberos Keytab",
      description = "Indicates that the Spark application should use a principal and keytab for Kerberos authentication",
      group = "CLUSTER",
      defaultValue = "NONE",
      displayPosition = 1000,
      dependsOn = "clusterType",
      triggeredByValue = {"YARN"}
   )
   public boolean useYarnKerberosKeytab;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Keytab Source",
      description = "Source for the Kerberos keytab used to launch the Spark application",
      group = "CLUSTER",
      defaultValue = "PROPERTIES_FILE",
      displayPosition = 1050,
      dependsOn = "useYarnKerberosKeytab",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(KeytabSourceChooserValues.class)
   public KeytabSource yarnKerberosKeytabSource;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "YARN Kerberos Keytab Path",
      description = "Absolute path to the Kerberos keytab used to launch the Spark application for the pipeline",
      group = "CLUSTER",
      displayPosition = 1100,
      dependsOn = "yarnKerberosKeytabSource",
      triggeredByValue = {"PIPELINE"}
   )
   public String yarnKerberosKeytab;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Keytab Credential Function",
      description = "Credential function to retrieve the base64 encoded keytab from a credential store.",
      displayPosition = 1150,
      dependsOn = "yarnKerberosKeytabSource",
      triggeredByValue = {"PIPELINE_CREDENTIAL_STORE"},
      group = "CLUSTER",
      upload = Upload.BASE64
   )
   public CredentialValue yarnKerberosKeytabBase64Bytes;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "YARN Kerberos Principal",
      description = "Name of the Kerberos principal used to launch the Spark application for the pipeline.  Must be present in the keytab specified above.",
      group = "CLUSTER",
      defaultValue = "name@DOMAIN",
      displayPosition = 1200,
      dependsOn = "yarnKerberosKeytabSource",
      triggeredByValue = {"PIPELINE", "PIPELINE_CREDENTIAL_STORE"}
   )
   public String yarnKerberosPrincipal;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Cluster Callback URL",
      description = "Optional callback URL for the Spark cluster to use to contact this Transformer instance. Use this format: http://<hostname>:<port>",
      displayPosition = 5,
      group = "ADVANCED",
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "^executionMode",
   triggeredByValues = {"BATCH", "STREAMING"}
)}
   )
   public String callbackUrl;

   public ClusterConfig() {
      this.clusterType = SparkClusterType.LOCAL;
      this.sparkMasterUrl = "local[*]";
      this.deployMode = SparkDeployMode.CLIENT;
      this.sparkAppName = "${pipeline:title()}";
      this.stagingDir = "/streamsets";
      this.yarnKerberosKeytabSource = KeytabSource.PROPERTIES_FILE;
      this.yarnKerberosPrincipal = "name@DOMAIN";
   }
}
