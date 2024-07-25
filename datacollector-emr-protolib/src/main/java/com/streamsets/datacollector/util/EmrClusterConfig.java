package com.streamsets.datacollector.util;

import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import java.util.Properties;
import org.apache.commons.lang3.StringUtils;

public class EmrClusterConfig {
   private static final String ENABLE_EMR_DEBUGGING = "enableEMRDebugging";
   Properties props;

   public EmrClusterConfig(Properties props) {
      this.props = props;
   }

   public String getAccessKey() {
      return this.props.getProperty("accessKey");
   }

   public boolean isVisibleToAllUsers() {
      return Boolean.parseBoolean(this.props.getProperty("visibleToAllUsers"));
   }

   public String getSecretKey() {
      return this.props.getProperty("secretKey");
   }

   public String getUserRegion() {
      return this.props.getProperty("userRegion");
   }

   public String getS3StagingUri() {
      return this.props.getProperty("s3StagingUri");
   }

   public boolean isLoggingEnabled() {
      return Boolean.parseBoolean(this.props.getProperty("loggingEnabled"));
   }

   public boolean isProvisionNewCluster() {
      return Boolean.parseBoolean(this.props.getProperty("emrClusterOption"));
   }

   public String getClusterPrefix() {
      return this.props.getProperty("clusterPrefix");
   }

   public String getEMRVersion() {
      return this.props.getProperty("emrVersion");
   }

   public String getClusterId() {
      return this.props.getProperty("clusterId");
   }

   public String getServiceRole() {
      return this.props.getProperty("serviceRole");
   }

   public boolean isTerminateCluster() {
      return Boolean.parseBoolean(this.props.getProperty("terminateCluster"));
   }

   public String getJobFlowRole() {
      return this.props.getProperty("jobFlowRole");
   }

   public String getEc2SubnetId() {
      return this.props.getProperty("ec2SubnetId");
   }

   public String getMasterSecurityGroup() {
      return this.props.getProperty("masterSecurityGroup");
   }

   public String getSlaveSecurityGroup() {
      return this.props.getProperty("slaveSecurityGroup");
   }

   public String getServiceAccessSecurityGroup() {
      return this.props.getProperty("serviceAccessScurityGroup");
   }

   public int getInstanceCount() {
      return Integer.parseInt(this.props.getProperty("instanceCount"));
   }

   public String getMasterInstanceType() {
      return this.props.getProperty("masterInstanceType");
   }

   public String getSlaveInstanceType() {
      return this.props.getProperty("slaveInstanceType");
   }

   public boolean isEnableEmrDebugging() {
      return Boolean.parseBoolean(this.props.getProperty("enableEMRDebugging"));
   }

   public String getS3LogUri() {
      return this.props.getProperty("s3LogUri");
   }

   public int getStepConcurrency() {
      String steps = this.props.getProperty("stepConcurrency");
      return steps != null ? Integer.parseInt(steps) : 1;
   }

   public AWSCredentialMode getAwsCredentialMode() {
      String credentialModeStr = this.props.getProperty("awsCredentialMode");
      return StringUtils.isNotBlank(credentialModeStr) ? AWSCredentialMode.valueOf(credentialModeStr) : null;
   }
}
