package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.lib.aws.AwsInstanceType;
import com.streamsets.pipeline.lib.aws.AwsInstanceTypeChooserValues;
import com.streamsets.pipeline.stage.lib.aws.AWSConfig;
import com.streamsets.pipeline.stage.lib.aws.AWSRetryPolicyConfig;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.aws.AwsRegionChooserValues;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.commons.lang3.StringUtils;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Amazon EMR Cluster Manager",
   type = "STREAMSETS_AWS_EMR_CLUSTER",
   description = "Connects to Amazon EMR",
   version = 6,
   upgraderDef = "upgrader/EMRClusterConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(EMRClusterConnectionGroups.class)
public class EMRClusterConnection {
   public static final String TYPE = "STREAMSETS_AWS_EMR_CLUSTER";
   public static final String SERVICE_ROLE_DEFAULT = "EMR_DefaultRole";
   public static final String JOB_FLOW_ROLE_DEFAULT = "EMR_EC2_DefaultRole";
   public static final int MAX_BOOTSTRAP_ACTION_COUNT = 16;
   @ConfigDefBean
   public AWSConfig awsConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "US_WEST_2",
      label = "AWS Region",
      description = "The AWS region for EMR.",
      displayPosition = 1000,
      group = "#0"
   )
   @ValueChooserModel(AwsRegionChooserValues.class)
   public AwsRegion region;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Endpoint",
      description = "Custom endpoint",
      group = "#0",
      dependsOn = "region",
      triggeredByValue = {"OTHER"},
      displayPosition = 1200
   )
   public String customRegion;
   @ConfigDef(
      required = true,
      defaultValue = "",
      type = Type.STRING,
      label = "S3 Staging URI",
      description = "S3 URI where resources are staged for pipeline execution. Use the format: s3://<path>.",
      group = "#0",
      displayPosition = 1500
   )
   public String s3StagingUri;
   @ConfigDef(
      required = true,
      defaultValue = "EXISTING_CLUSTER",
      type = Type.MODEL,
      label = "Define Cluster Start Option",
      description = "Select cluster type",
      displayPosition = 1900,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(EmrClusterOptionChooser.class)
   public EmrClusterOption emrClusterOption;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Provisioned Product Name",
      group = "#0",
      displayPosition = 2000,
      dependencies = {@Dependency(
   configName = "generateProductName",
   triggeredByValues = {"false"}
)}
   )
   public String provisionedProductName;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Generate Product Name",
      description = "Auto generate a product name",
      group = "#0",
      displayPosition = 2005,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"AWS_SERVICE_CATALOG"}
   )
   public Boolean generateProductName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Product ID",
      description = "Provide Product ID",
      group = "#0",
      displayPosition = 2100,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"AWS_SERVICE_CATALOG"}
   )
   public String productId;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Version Name",
      description = "Provide Version Name",
      group = "#0",
      displayPosition = 2200,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"AWS_SERVICE_CATALOG"}
   )
   public String versionName;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Parameters",
      defaultValue = "{}",
      description = "Provide Parameters",
      group = "#0",
      displayPosition = 2300,
      displayMode = DisplayMode.BASIC,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"AWS_SERVICE_CATALOG"}
   )
   public Map<String, String> parameters;
   @ConfigDef(
      required = false,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Define Bootstrap Actions",
      description = "Enables actions to be executed on bootstraping a pipeline",
      group = "#0",
      displayPosition = 2100,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public boolean defineBootstrapActions;
   @ConfigDef(
      required = true,
      defaultValue = "IN_S3",
      type = Type.MODEL,
      label = "Bootstrap Actions Source",
      description = "Defines where bootstrap action should be taken from",
      displayPosition = 2110,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "defineBootstrapActions",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(BootstrapActionSourceChooser.class)
   public BootstrapActionSource bootstrapActionSource;
   @ConfigDef(
      required = true,
      label = "Bootstrap Actions",
      description = "S3 URIs of bootstrap actions and their arguments",
      type = Type.MODEL,
      defaultValue = "[]",
      displayPosition = 2120,
      group = "#0",
      dependsOn = "bootstrapActionSource",
      triggeredByValue = {"IN_S3"}
   )
   @ListBeanModel
   public List bootstrapActions;
   @ConfigDef(
      required = true,
      label = "Bootstrap Action Scripts",
      description = "Contents of bootstrap actions",
      type = Type.MODEL,
      defaultValue = "[]",
      displayPosition = 2130,
      group = "#0",
      dependsOn = "bootstrapActionSource",
      triggeredByValue = {"IN_PIPELINE"}
   )
   @ListBeanModel
   public List bootstrapActionScripts;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Cluster ID",
      group = "#0",
      displayPosition = 2500,
      dependencies = {@Dependency(
   configName = "emrClusterOption",
   triggeredByValues = {"EXISTING_CLUSTER"}
), @Dependency(
   configName = "clusterByNameAndTags",
   triggeredByValues = {"false"}
)}
   )
   public String clusterId;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "EMR Version",
      group = "#0",
      displayPosition = 3000,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String emrVersion;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Cluster Name Prefix",
      group = "#0",
      displayPosition = 3100,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String clusterPrefix;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Terminate Cluster",
      description = "Terminates the cluster when the pipeline stops",
      group = "#0",
      displayPosition = 3200,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public boolean terminateCluster;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Logging Enabled",
      group = "#0",
      description = "Copies cluster log files to the specified S3 location. Use to enable continued access to log files.",
      displayPosition = 3300,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public boolean loggingEnabled;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "S3 Log URI",
      description = "S3 URI to store log files. Use the format: s3://<path>.",
      group = "#0",
      displayPosition = 3500,
      dependencies = {@Dependency(
   configName = "emrClusterOption",
   triggeredByValues = {"PROVISION_CLUSTER"}
), @Dependency(
   configName = "loggingEnabled",
   triggeredByValues = {"true"}
)}
   )
   public String s3LogUri;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "EMR_DefaultRole",
      label = "Service Role",
      description = "EMR role used by the cluster when provisioning resources and performing other service-level tasks",
      group = "#0",
      displayPosition = 4000,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String serviceRole;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "EMR_EC2_DefaultRole",
      label = "Job Flow Role",
      description = "EMR role for EC2. Used by EC2 instances within the cluster.",
      group = "#0",
      displayPosition = 4100,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String jobFlowRole;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "SSH EC2 Key ID",
      description = "ID of the EC2 SSH key to be used on nodes of the cluster",
      group = "#0",
      displayPosition = 4150,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String sshEc2KeyId;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Visible to All Users",
      group = "#0",
      displayPosition = 4200,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public boolean visibleToAllUsers;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "EC2 Subnet ID",
      description = "ID of the EC2 subnet to launch the cluster in",
      group = "#0",
      displayPosition = 4500,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String ec2SubnetId;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Master Security Group",
      description = "ID of the security group for the master node",
      group = "#0",
      displayPosition = 4700,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String masterSecurityGroup;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Slave Security Group",
      description = "ID of the security group for slave nodes",
      group = "#0",
      displayPosition = 4800,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String slaveSecurityGroup;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Service Access Security Group",
      description = "ID of the security group for the Amazon EMR service to access clusters in VPC private subnets",
      group = "#0",
      displayPosition = 4900,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public String serviceAccessSecurityGroup;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "2",
      label = "Instance Count",
      description = "EC2 instances in the cluster. Minimum of 2. Adding instances for multiple partitions can improve performance.",
      group = "#0",
      min = 2L,
      displayPosition = 5000,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public int instanceCount;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Step Concurrency",
      description = "Number of EMR steps this cluster can run concurrently",
      group = "#0",
      min = 1L,
      displayPosition = 5000,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   public int stepConcurrency;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Master Instance Type",
      group = "#0",
      displayPosition = 7000,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   @ValueChooserModel(AwsInstanceTypeChooserValues.class)
   public AwsInstanceType masterInstanceType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Master Instance Type (Custom)",
      group = "#0",
      displayPosition = 7100,
      dependencies = {@Dependency(
   configName = "emrClusterOption",
   triggeredByValues = {"PROVISION_CLUSTER"}
), @Dependency(
   configName = "masterInstanceType",
   triggeredByValues = {"OTHER"}
)}
   )
   public String masterInstanceTypeCustom;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Slave Instance Type",
      group = "#0",
      displayPosition = 8000,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"}
   )
   @ValueChooserModel(AwsInstanceTypeChooserValues.class)
   public AwsInstanceType slaveInstanceType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Slave Instance Type (Custom)",
      group = "#0",
      displayPosition = 8100,
      dependencies = {@Dependency(
   configName = "emrClusterOption",
   triggeredByValues = {"PROVISION_CLUSTER"}
), @Dependency(
   configName = "slaveInstanceType",
   triggeredByValues = {"OTHER"}
)}
   )
   public String slaveInstanceTypeCustom;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "AWS Cluster Tags",
      description = "AWS tags to assign to all EMR clusters provisioned by the connection.",
      displayPosition = 8300,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"PROVISION_CLUSTER"},
      group = "#0"
   )
   @ListBeanModel
   public List customTags;
   @ConfigDefBean
   public AWSRetryPolicyConfig retryPolicyConfig;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Cluster by Name and Tags",
      defaultValue = "false",
      description = "Select a cluster filtered by cluster name and cluster tags",
      group = "#0",
      displayPosition = 2400,
      dependsOn = "emrClusterOption",
      triggeredByValue = {"EXISTING_CLUSTER"}
   )
   public boolean clusterByNameAndTags;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Cluster Name",
      group = "#0",
      displayPosition = 2500,
      dependencies = {@Dependency(
   configName = "emrClusterOption",
   triggeredByValues = {"EXISTING_CLUSTER"}
), @Dependency(
   configName = "clusterByNameAndTags",
   triggeredByValues = {"true"}
)}
   )
   public String clusterName;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Cluster Tags",
      group = "#0",
      displayPosition = 2600,
      defaultValue = "[]",
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "emrClusterOption",
   triggeredByValues = {"EXISTING_CLUSTER"}
), @Dependency(
   configName = "clusterByNameAndTags",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List clusterTags;
   public static final String AWS_CREDENTIAL_MODE = "awsCredentialMode";
   public static final String ACCESS_KEY = "accessKey";
   public static final String SECRET_KEY = "secretKey";
   public static final String USER_REGION = "userRegion";
   public static final String USER_REGION_CUSTOM = "userRegionCustom";
   public static final String S3_STAGING_URI = "s3StagingUri";
   public static final String PROVISION_NEW_CLUSTER = "emrClusterOption";
   public static final String EMR_VERSION = "emrVersion";
   public static final String CLUSTER_PREFIX = "clusterPrefix";
   public static final String CLUSTER_ID = "clusterId";
   public static final String TERMINATE_CLUSTER = "terminateCluster";
   public static final String SERVICE_ROLE = "serviceRole";
   public static final String JOB_FLOW_ROLE = "jobFlowRole";
   public static final String EC2_SUBNET_ID = "ec2SubnetId";
   public static final String MASTER_SECURITY_GROUP = "masterSecurityGroup";
   public static final String SLAVE_SECURITY_GROUP = "slaveSecurityGroup";
   public static final String SERVICE_ACCESS_SECURITY_GROUP = "serviceAccessScurityGroup";
   public static final String INSTANCE_COUNT = "instanceCount";
   public static final String MASTER_INSTANCE_TYPE = "masterInstanceType";
   public static final String MASTER_INSTANCE_TYPE_CUSTOM = "masterInstanceTypeCustom";
   public static final String SLAVE_INSTANCE_TYPE = "slaveInstanceType";
   public static final String SLAVE_INSTANCE_TYPE_CUSTOM = "slaveInstanceTypeCustom";
   public static final String S3_LOG_URI = "s3LogUri";
   public static final String VISIBLE_TO_ALL_USERS = "visibleToAllUsers";
   public static final String LOGGING_ENABLED = "loggingEnabled";
   public static final String STEP_CONCURRENCY = "stepConcurrency";
   public static final String CLUSTER_NAME = "clusterName";
   public static final String CLUSTER_BY_NAME_AND_TAGS = "clusterByNameAndTags";
   public static final String PROVISIONED_PRODUCT_NAME = "provisionedProductName";
   public static final String GENERATE_PRODUCT_NAME = "generateProductName";

   public EMRClusterConnection() {
      this.emrClusterOption = EmrClusterOption.EXISTING_CLUSTER;
      this.provisionedProductName = "";
      this.parameters = new HashMap();
      this.defineBootstrapActions = false;
      this.bootstrapActionSource = BootstrapActionSource.IN_S3;
      this.bootstrapActions = new ArrayList();
      this.bootstrapActionScripts = new ArrayList();
      this.clusterId = "";
      this.terminateCluster = true;
      this.stepConcurrency = 10;
      this.customTags = new ArrayList();
      this.clusterTags = new ArrayList();
   }

   public String getUserRegion() {
      return this.region != AwsRegion.OTHER ? this.region.getId() : this.customRegion;
   }

   public String getMasterInstanceType() {
      return this.masterInstanceType != null && this.masterInstanceType != AwsInstanceType.OTHER ? this.masterInstanceType.getId() : this.masterInstanceTypeCustom;
   }

   public String getSlaveInstanceType() {
      return this.slaveInstanceType != null && this.slaveInstanceType != AwsInstanceType.OTHER ? this.slaveInstanceType.getId() : this.slaveInstanceTypeCustom;
   }

   public Properties convertToProperties() throws StageException {
      Properties props = new Properties();
      if (this.awsConfig != null && this.awsConfig.awsAccessKeyId != null) {
         props.setProperty("accessKey", this.awsConfig.awsAccessKeyId.get());
      }

      if (this.awsConfig != null && this.awsConfig.awsSecretAccessKey != null) {
         props.setProperty("secretKey", this.awsConfig.awsSecretAccessKey.get());
      }

      props.setProperty("userRegion", this.getUserRegion());
      props.setProperty("s3StagingUri", this.s3StagingUri);
      props.setProperty("emrClusterOption", Boolean.toString(this.isClusterProvisioning()));
      props.setProperty("emrVersion", this.emrVersion);
      props.setProperty("clusterPrefix", this.clusterPrefix);
      props.setProperty("clusterId", this.clusterId);
      props.setProperty("serviceRole", this.serviceRole);
      props.setProperty("jobFlowRole", this.jobFlowRole);
      props.setProperty("ec2SubnetId", this.ec2SubnetId);
      props.setProperty("terminateCluster", Boolean.toString(this.terminateCluster));
      props.setProperty("masterSecurityGroup", this.masterSecurityGroup);
      props.setProperty("slaveSecurityGroup", this.slaveSecurityGroup);
      if (StringUtils.isNotBlank(this.serviceAccessSecurityGroup)) {
         props.setProperty("serviceAccessScurityGroup", this.serviceAccessSecurityGroup);
      }

      props.setProperty("instanceCount", Integer.toString(this.instanceCount));
      props.setProperty("masterInstanceType", this.getMasterInstanceType());
      props.setProperty("slaveInstanceType", this.getSlaveInstanceType());
      props.setProperty("visibleToAllUsers", Boolean.toString(this.visibleToAllUsers));
      props.setProperty("s3LogUri", this.s3LogUri);
      props.setProperty("loggingEnabled", Boolean.toString(this.loggingEnabled));
      props.setProperty("stepConcurrency", String.valueOf(this.stepConcurrency));
      props.setProperty("generateProductName", Boolean.toString(this.generateProductName));
      props.setProperty("provisionedProductName", this.provisionedProductName);
      if (this.awsConfig != null && this.awsConfig.credentialMode != null) {
         props.setProperty("awsCredentialMode", this.awsConfig.credentialMode.name());
      }

      props.setProperty("clusterByNameAndTags", Boolean.toString(this.clusterByNameAndTags));
      if (StringUtils.isNotEmpty(this.clusterName)) {
         props.setProperty("clusterName", this.clusterName);
      }

      return props;
   }

   public boolean isClusterProvisioning() {
      return this.emrClusterOption == EmrClusterOption.PROVISION_CLUSTER;
   }
}
