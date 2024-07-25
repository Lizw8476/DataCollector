package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.lib.aws.AWSConfig;
import com.streamsets.pipeline.stage.lib.aws.AWSRetryPolicyConfig;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.aws.AwsRegionChooserValues;
import java.util.ArrayList;
import java.util.List;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Amazon EMR Serverless",
   type = "STREAMSETS_AWS_EMR_SERVERLESS",
   description = "Connects to Amazon EMR Serverless",
   version = 2,
   upgraderDef = "upgrader/EMRServerlessConnection.yaml",
   supportedEngines = {ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(EMRServerlessConnectionGroups.class)
public class EMRServerlessConnection {
   public static final String TYPE = "STREAMSETS_AWS_EMR_SERVERLESS";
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
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Create a New Application",
      description = "Creates a new application when the pipeline starts",
      group = "#0",
      displayPosition = 2000
   )
   public boolean createNewApplication = false;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Application ID",
      group = "#0",
      displayPosition = 2500,
      dependencies = {@Dependency(
   configName = "createNewApplication",
   triggeredByValues = {"false"}
), @Dependency(
   configName = "applicationByNameAndTags",
   triggeredByValues = {"false"}
)}
   )
   public String applicationId = "";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "arn:aws:iam::<account-id>:role/role-name",
      label = "Runtime Role ARN",
      description = "The IAM role assumed by the job. This role must have permissions to access your data sources, targets, scripts, and any libraries used by the job.",
      group = "#0",
      displayPosition = 2520
   )
   public CredentialValue runtimeRoleArn;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "EMR Version",
      defaultValue = "emr-6.8.0",
      group = "#0",
      displayPosition = 3000,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public String emrVersion = "emr-6.8.0";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Application Name Prefix",
      group = "#0",
      displayPosition = 3100,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public String applicationPrefix;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Stop Application",
      description = "Stop the application when the pipeline stops",
      group = "#0",
      displayPosition = 3200,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public boolean stopApplication = true;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "[]",
      label = "Subnet IDs",
      description = "Subnet IDs for customer VPC connectivity",
      group = "#0",
      displayPosition = 4500,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public List subnetIds = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "[]",
      label = "Security Group IDs",
      description = "Security group IDs for customer VPC connectivity",
      group = "#0",
      displayPosition = 4500,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public List securityGroupIds = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "400",
      label = "Maximum CPU (vCPU)",
      description = "Maximum CPU that all concurrently running EMR Serverless jobs can use",
      group = "#0",
      displayPosition = 4600,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public int maximumCpu = 400;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "3000",
      label = "Maximum Memory (GB)",
      description = "Maximum memory that all concurrently running EMR Serverless jobs can use",
      group = "#0",
      displayPosition = 4610,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public int maximumMemory = 3000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "20000",
      label = "Maximum Disk (GB)",
      description = "Maximum storage resources that all concurrently running EMR Serverless jobs can consume",
      group = "#0",
      displayPosition = 4620,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "createNewApplication",
      triggeredByValue = {"true"}
   )
   public int maximumDisk = 20000;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Logging Enabled",
      group = "#0",
      description = "Copies job run log files to the specified S3 location. Use to enable continued access to log files.",
      displayPosition = 4630,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean loggingEnabled;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "S3 Log URI",
      description = "S3 URI to store log files. Use the format: s3://<path>",
      group = "#0",
      displayPosition = 4640,
      dependsOn = "loggingEnabled",
      triggeredByValue = {"true"}
   )
   public String s3LogUri;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "AWS Tags",
      description = "AWS tags to assign to all EMR Serverless applications and job runs created by the connection",
      displayPosition = 8300,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ListBeanModel
   public List customTags = new ArrayList();
   @ConfigDefBean
   public AWSRetryPolicyConfig retryPolicyConfig;
   @ConfigDef(
      required = true,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Application by Name and Tags",
      description = "Select an application filtered by name and tags",
      group = "#0",
      displayPosition = 2400,
      dependsOn = "createNewApplication",
      triggeredByValue = {"false"}
   )
   public boolean applicationByNameAndTags;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "EMR Application Name",
      description = "Name of EMR serverless application",
      group = "#0",
      displayPosition = 2500,
      dependencies = {@Dependency(
   configName = "createNewApplication",
   triggeredByValues = {"false"}
), @Dependency(
   configName = "applicationByNameAndTags",
   triggeredByValues = {"true"}
)}
   )
   public String emrApplicationName;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "EMR Application Tags",
      description = "Tags added to EMR serverless application",
      group = "#0",
      displayPosition = 2510,
      defaultValue = "[]",
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "createNewApplication",
   triggeredByValues = {"false"}
), @Dependency(
   configName = "applicationByNameAndTags",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List emrApplicationTags = new ArrayList();

   public String getUserRegion() {
      return this.region != AwsRegion.OTHER ? this.region.getId() : this.customRegion;
   }
}
