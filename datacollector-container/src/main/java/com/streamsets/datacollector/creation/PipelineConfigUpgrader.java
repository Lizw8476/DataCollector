package com.streamsets.datacollector.creation;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.streamsets.datacollector.config.PipelineState;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.lib.aws.SseOption;
import com.streamsets.pipeline.stage.common.emr.BootstrapActionSource;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineConfigUpgrader implements StageUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineConfigUpgrader.class);
   public static final String GOOGLE_CLOUD_CONFIG_PREFIX = "googleCloudConfig.";
   public static final String GOOGLE_CLOUD_CREDENTIALS_CONFIG_PREFIX = "googleCloudCredentialsConfig.";
   public static final String ENABLE_EMR_DEBUGGING_CONFIG_FIELD = "enableEMRDebugging";
   public static final String USE_IAM_ROLES_CONFIG_FIELD = "useIAMRoles";
   public static final String SDC_OLD_EMR_CONFIG = "amazonEMRConfig";
   public static final String SDC_NEW_EMR_CONNECTION = "sdcEmrConnection";
   public static final String TRANSFORMER_EMR_CONFIG = "transformerEMRConfig";
   public static final String TRANSFORMER_NEW_EMR_CONNECTION = "transformerEmrConnection";
   public static final String EMR_SERVERLESS_CONFIG_PREFIX = "emrServerlessConnection.";
   private static final Set PROPERTIES_TO_CHECK_FOR_CUSTOM = ImmutableSet.of("amazonEMRConfig.userRegion", "amazonEMRConfig.masterInstanceType", "amazonEMRConfig.slaveInstanceType");

   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int to = context.getToVersion();
      switch (context.getFromVersion()) {
         case 0:
         case 1:
            this.upgradeV1ToV2(configs);
            if (to == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            if (to == 3) {
               break;
            }
         case 3:
            this.upgradeV3ToV4(configs);
            if (to == 4) {
               break;
            }
         case 4:
            this.upgradeV4ToV5(configs);
            if (to == 5) {
               break;
            }
         case 5:
            this.upgradeV5ToV6(configs);
            if (to == 6) {
               break;
            }
         case 6:
            this.upgradeV6ToV7(configs);
            if (to == 7) {
               break;
            }
         case 7:
            this.upgradeV7ToV8(configs);
            if (to == 8) {
               break;
            }
         case 8:
            this.upgradeV8ToV9(configs);
            if (to == 9) {
               break;
            }
         case 9:
            this.upgradeV9ToV10(configs);
            if (to == 10) {
               break;
            }
         case 10:
            this.upgradeV10ToV11(configs);
            if (to == 11) {
               break;
            }
         case 11:
            this.upgradeV11ToV12(configs);
            if (to == 12) {
               break;
            }
         case 12:
            this.upgradeV12ToV13(configs);
            if (to == 13) {
               break;
            }
         case 13:
            this.upgradeV13ToV14(configs);
            if (to == 14) {
               break;
            }
         case 14:
            this.upgradeV14ToV15(configs);
            if (to == 15) {
               break;
            }
         case 15:
            this.upgradeV15ToV16(configs);
            if (to == 16) {
               break;
            }
         case 16:
            this.upgradeV16ToV17(configs);
            if (to == 17) {
               break;
            }
         case 17:
            this.upgradeV17ToV18(configs);
            if (to == 18) {
               break;
            }
         case 18:
            this.upgradeV18ToV19(configs);
            if (to == 19) {
               break;
            }
         case 19:
            upgradeV19ToV20(configs);
            if (to == 20) {
               break;
            }
         case 20:
            this.upgradeV20ToV21(configs);
            if (to == 21) {
               break;
            }
         case 21:
            this.upgradeV21ToV22(configs);
            if (to == 22) {
               break;
            }
         case 22:
            this.upgradeV22ToV23(configs);
            if (to == 23) {
               break;
            }
         case 23:
            this.upgradeV23ToV24(configs);
            if (to == 24) {
               break;
            }
         case 24:
            this.upgradeV24ToV25(configs);
            if (to == 25) {
               break;
            }
         case 25:
            this.upgradeV25ToV26(configs);
            if (to == 26) {
               break;
            }
         case 26:
            this.upgradeV26ToV27(configs);
            if (to == 27) {
               break;
            }
         case 27:
            this.upgradeV27ToV28(configs);
            if (to == 28) {
               break;
            }
         case 28:
            this.upgradeV28ToV29(configs);
            if (to == 29) {
               break;
            }
         case 29:
            this.upgradeV29ToV30(configs);
            if (to == 30) {
               break;
            }
         case 30:
            this.upgradeV30ToV31(configs);
            if (to == 31) {
               break;
            }
         case 31:
            this.upgradeV31ToV32(configs);
            if (to == 32) {
               break;
            }
         case 32:
            this.upgradeV32ToV33(configs);
            if (to == 33) {
               break;
            }
         case 33:
            this.upgradeV33ToV34(configs);
            if (to == 34) {
               break;
            }
         case 34:
            this.upgradeV34ToV35(configs);
            if (to == 35) {
               break;
            }
         case 35:
            this.upgradeV35ToV36(configs);
            if (to == 36) {
               break;
            }
         case 36:
            if (to == 37) {
               break;
            }
         case 37:
            this.upgradeV37ToV38(configs);
            if (to != 38) {
               throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
            }
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{context.getFromVersion()}));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      boolean found = false;
      Iterator var3 = configs.iterator();

      while(var3.hasNext()) {
         Config config = (Config)var3.next();
         if (config.getName().equals("executionMode")) {
            found = true;
         }
      }

      if (!found) {
         configs.add(new Config("executionMode", ExecutionMode.STANDALONE));
      }

   }

   private void upgradeV3ToV4(List configs) {
      boolean found = false;
      int index = 0;
      String sourceName = null;

      for(int i = 0; i < configs.size(); ++i) {
         Config config = (Config)configs.get(i);
         if (config.getName().equals("executionMode")) {
            if (config.getValue().equals("CLUSTER")) {
               found = true;
               index = i;
            }
         } else if (config.getName().equals("sourceName")) {
            sourceName = config.getValue().toString();
         }
      }

      if (found) {
         configs.remove(index);
         Utils.checkNotNull(sourceName, "Source stage name cannot be null");
         configs.add(new Config("executionMode", sourceName.contains("ClusterHdfsDSource") ? ExecutionMode.CLUSTER_BATCH : ExecutionMode.CLUSTER_YARN_STREAMING));
      }

   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("shouldRetry", false));
      configs.add(new Config("retryAttempts", -1));
      configs.add(new Config("notifyOnStates", ImmutableList.of(PipelineState.RUN_ERROR, PipelineState.STOPPED, PipelineState.FINISHED)));
      configs.add(new Config("emailIDs", Collections.emptyList()));
   }

   private void upgradeV4ToV5(List configs) {
      configs.add(new Config("statsAggregatorStage", null));
   }

   private void upgradeV5ToV6(List configs) {
      configs.add(new Config("webhookConfigs", Collections.emptyList()));
   }

   private void upgradeV6ToV7(List configs) {
      configs.add(new Config("workerCount", 0));
   }

   private void upgradeV7ToV8(List configs) {
      boolean isClusterExecutionMode = isPipelineClusterMode(configs);
      if (isClusterExecutionMode) {
         Config statsAggregatorStageConfig = getStatsAggregatorStageConfig(configs);
         if (statsAggregatorStageConfig != null) {
            String statsAggregatorStage = (String)statsAggregatorStageConfig.getValue();
            if (statsAggregatorStage != null && statsAggregatorStage.contains("streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1")) {
               LOG.warn("Cluster Pipeline Stats Aggregator is set to {} from {}", "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsNullDTarget::1", "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1");
               configs.remove(statsAggregatorStageConfig);
               configs.add(new Config("statsAggregatorStage", "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsNullDTarget::1"));
            }
         }
      }

   }

   public static boolean isPipelineClusterMode(List<Config> configs) {
      Set clusterExecutionModes = (Set)Arrays.stream(ExecutionMode.values()).filter((executionMode) -> {
         return executionMode.name().contains("CLUSTER");
      }).map(Enum::name).collect(Collectors.toSet());
      return configs.stream().anyMatch((config) -> {
         return config.getName().equals("executionMode") && clusterExecutionModes.contains(config.getValue().toString());
      });
   }

   private static Config getStatsAggregatorStageConfig(List<Config> configs) {
      List statsAggregatorConfigList = (List)configs.stream().filter((config) -> {
         return config.getName().equals("statsAggregatorStage");
      }).collect(Collectors.toList());
      return !statsAggregatorConfigList.isEmpty() ? (Config)statsAggregatorConfigList.get(0) : null;
   }

   private void upgradeV8ToV9(List<Config> configs) {
      Config edgeHttpUrlConfig = (Config)configs.stream().filter((config) -> {
         return config.getName().equals("edgeHttpUrl");
      }).findFirst().orElse(null);
      if (edgeHttpUrlConfig == null) {
         configs.add(new Config("edgeHttpUrl", "http://localhost:18633"));
      }

   }

   private void upgradeV9ToV10(List<Config> configs) {
      Config edgeHttpUrlConfig = (Config)configs.stream().filter((config) -> {
         return config.getName().equals("testOriginStage");
      }).findFirst().orElse(null);
      if (edgeHttpUrlConfig == null) {
         configs.add(new Config("testOriginStage", "streamsets-datacollector-dev-lib::com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource::3"));
      }

      this.addAmazonEmrConfigs(configs);
   }

   private void addAmazonEmrConfigs(List configs) {
      String amazonEmrConfigPrefix = "amazonEMRConfig.";
      this.addEmrConfigs(configs, amazonEmrConfigPrefix);
      configs.add(new Config(amazonEmrConfigPrefix + "enableEMRDebugging", true));
      configs.add(new Config("logLevel", "INFO"));
   }

   private void upgradeV10ToV11(List configs) {
      for(int i = 0; i < configs.size(); ++i) {
         if (PROPERTIES_TO_CHECK_FOR_CUSTOM.contains(((Config)configs.get(i)).getName()) && "CUSTOM".equals(((Config)configs.get(i)).getValue())) {
            configs.set(i, new Config(((Config)configs.get(i)).getName(), "OTHER"));
         }
      }

   }

   private void upgradeV11ToV12(List<Config> configs) {
      List memoryLimits = (List)configs.stream().filter((config) -> {
         return config.getName().startsWith("memoryLimit");
      }).collect(Collectors.toList());
      configs.removeAll(memoryLimits);
   }

   private void upgradeV12ToV13(List configs) {
      this.addClusterConfigs(configs);
      this.addDatabricksConfigs(configs);
      this.addLivyConfigs(configs);
   }

   private void addClusterConfigs(List<Config> configs) {
      configs.add(new Config("clusterConfig.clusterType", "LOCAL"));
      configs.add(new Config("clusterConfig.sparkMasterUrl", "local[*]"));
      configs.add(new Config("clusterConfig.deployMode", "CLIENT"));
      configs.add(new Config("clusterConfig.hadoopUserName", "hdfs"));
      configs.add(new Config("clusterConfig.stagingDir", "/streamsets"));
   }

   private void addDatabricksConfigs(List configs) {
      configs.add(new Config("databricksConfig.baseUrl", null));
      configs.add(new Config("databricksConfig.credentialType", null));
      configs.add(new Config("databricksConfig.username", null));
      configs.add(new Config("databricksConfig.password", null));
      configs.add(new Config("databricksConfig.token", null));
      configs.add(new Config("databricksConfig.clusterConfig", "{\n    \"num_workers\": 8,\n    \"spark_version\": \"5.3.x-scala2.11\",\n    \"node_type_id\": \"i3.xlarge\"\n}"));
   }

   private void addLivyConfigs(List configs) {
      configs.add(new Config("livyConfig.baseUrl", null));
      configs.add(new Config("livyConfig.username", null));
      configs.add(new Config("livyConfig.password", null));
   }

   private void upgradeV13ToV14(List configs) {
      configs.add(new Config("databricksConfig.provisionNewCluster", true));
      configs.add(new Config("databricksConfig.clusterId", null));
      configs.add(new Config("databricksConfig.terminateCluster", false));
   }

   private void upgradeV14ToV15(List configs) {
      configs.add(new Config("ludicrousMode", false));
      configs.add(new Config("ludicrousModeInputCount", false));
      configs.add(new Config("advancedErrorHandling", false));
      configs.add(new Config("triggerInterval", 2000));
   }

   private void upgradeV15ToV16(List configs) {
      configs.add(new Config("preprocessScript", ""));
   }

   private void upgradeV16ToV17(List configs) {
      String amazonEmrConfigPrefix = "transformerEMRConfig.";
      this.addEmrConfigs(configs, amazonEmrConfigPrefix);
      configs.add(new Config(amazonEmrConfigPrefix + "useIAMRoles", false));
      configs.add(new Config("clusterConfig.callbackUrl", null));
   }

   private void upgradeV17ToV18(List configs) {
      configs.add(new Config("transformerEMRConfig.serviceAccessSecurityGroup", null));
   }

   private void upgradeV18ToV19(List configs) {
      addDataprocConfigs(configs);
   }

   private void addEmrConfigs(List configs, String amazonEmrConfigPrefix) {
      configs.add(new Config(amazonEmrConfigPrefix + "userRegion", null));
      configs.add(new Config(amazonEmrConfigPrefix + "userRegionCustom", null));
      configs.add(new Config(amazonEmrConfigPrefix + "s3StagingUri", null));
      configs.add(new Config(amazonEmrConfigPrefix + "clusterPrefix", null));
      configs.add(new Config(amazonEmrConfigPrefix + "clusterId", null));
      configs.add(new Config(amazonEmrConfigPrefix + "terminateCluster", false));
      configs.add(new Config(amazonEmrConfigPrefix + "s3LogUri", null));
      configs.add(new Config(amazonEmrConfigPrefix + "serviceRole", "EMR_DefaultRole"));
      configs.add(new Config(amazonEmrConfigPrefix + "jobFlowRole", "EMR_EC2_DefaultRole"));
      configs.add(new Config(amazonEmrConfigPrefix + "visibleToAllUsers", true));
      configs.add(new Config(amazonEmrConfigPrefix + "loggingEnabled", true));
      configs.add(new Config(amazonEmrConfigPrefix + "ec2SubnetId", null));
      configs.add(new Config(amazonEmrConfigPrefix + "masterSecurityGroup", null));
      configs.add(new Config(amazonEmrConfigPrefix + "slaveSecurityGroup", null));
      configs.add(new Config(amazonEmrConfigPrefix + "instanceCount", 2));
      configs.add(new Config(amazonEmrConfigPrefix + "masterInstanceType", null));
      configs.add(new Config(amazonEmrConfigPrefix + "slaveInstanceType", null));
      configs.add(new Config(amazonEmrConfigPrefix + "masterInstanceTypeCustom", null));
      configs.add(new Config(amazonEmrConfigPrefix + "slaveInstanceTypeCustom", null));
      configs.add(new Config(amazonEmrConfigPrefix + "accessKey", null));
      configs.add(new Config(amazonEmrConfigPrefix + "secretKey", null));
      configs.add(new Config(amazonEmrConfigPrefix + "emrClusterOption", false));
   }

   private static void addDataprocConfigs(List configs) {
      addGCloudConfig(configs, "region", null);
      addGCloudConfig(configs, "customRegion", null);
      addGCloudConfig(configs, "gcsStagingUri", null);
      addGCloudConfig(configs, "create", false);
      addGCloudConfig(configs, "clusterPrefix", null);
      addGCloudConfig(configs, "version", "1.4-ubuntu18");
      addGCloudConfig(configs, "masterType", null);
      addGCloudConfig(configs, "workerType", null);
      addGCloudConfig(configs, "networkType", null);
      addGCloudConfig(configs, "network", null);
      addGCloudConfig(configs, "subnet", null);
      addGCloudConfig(configs, "tags", new ArrayList());
      addGCloudConfig(configs, "workerCount", 2);
      addGCloudConfig(configs, "clusterName", null);
      addGCloudConfig(configs, "terminate", false);
      addGCloudCredentialConfig(configs, "projectId");
      addGCloudCredentialConfig(configs, "credentialsProvider");
      addGCloudCredentialConfig(configs, "path");
      addGCloudCredentialConfig(configs, "credentialsFileContent");
   }

   private static void addGCloudConfig(List configs, String key, Object value) {
      configs.add(new Config("googleCloudConfig." + key, value));
   }

   private static void addGCloudCredentialConfig(List configs, String key) {
      configs.add(new Config("googleCloudCredentialsConfig." + key, null));
   }

   private static void upgradeV19ToV20(List configs) {
      String prefix = "transformerEMRConfig.";
      configs.add(new Config(prefix + "encryption", SseOption.NONE));
      configs.add(new Config(prefix + "kmsKeyId", null));
   }

   private void upgradeV20ToV21(List configs) {
      Set emrClusterFields = new HashSet();
      UpgraderUtils.insertAfterPrefix(configs, "", emrClusterFields, "");
      moveCommonEMRConfigsToConnection(configs, "amazonEMRConfig", "sdcEmrConnection", AWSCredentialMode.WITH_CREDENTIALS);
      UpgraderUtils.moveAllTo(configs, new String[]{"amazonEMRConfig.enableEMRDebugging", "enableEMRDebugging"});
      configs.add(new Config("sdcEmrConnection.emrVersion", "5.20.0"));
      Config useIAMRolesConfig = UpgraderUtils.getAndRemoveConfigWithName(configs, "transformerEMRConfig.useIAMRoles");
      UpgraderUtils.moveAllTo(configs, new String[]{"transformerEMRConfig.emrVersion", "transformerEmrConnection.emrVersion"});
      boolean useIAMRoles = false;
      Object useIAMRolesObj = useIAMRolesConfig.getValue();
      if (useIAMRolesObj instanceof String) {
         String useIAMRolesStr = (String)useIAMRolesObj;
         if (StringUtils.isNotBlank(useIAMRolesStr)) {
            useIAMRoles = Boolean.parseBoolean(useIAMRolesStr);
         }
      } else {
         useIAMRoles = BooleanUtils.isTrue((Boolean)useIAMRolesObj);
      }

      AWSCredentialMode transformerCredentialMode = AWSCredentialMode.WITH_CREDENTIALS;
      if (useIAMRoles) {
         transformerCredentialMode = AWSCredentialMode.WITH_IAM_ROLES;
      }

      moveCommonEMRConfigsToConnection(configs, "transformerEMRConfig", "transformerEmrConnection", transformerCredentialMode);
   }

   private void upgradeV21ToV22(List configs) {
      configs.add(new Config("sdcEmrConnection.stepConcurrency", 1));
      configs.add(new Config("transformerEmrConnection.stepConcurrency", 1));
   }

   private void upgradeV22ToV23(List configs) {
      configs.add(new Config("sdcEmrConnection.defineBootstrapActions", false));
      configs.add(new Config("sdcEmrConnection.bootstrapActionSource", BootstrapActionSource.IN_S3));
      configs.add(new Config("sdcEmrConnection.bootstrapActions", new ArrayList()));
      configs.add(new Config("sdcEmrConnection.bootstrapActionScripts", new ArrayList()));
      configs.add(new Config("transformerEmrConnection.defineBootstrapActions", false));
      configs.add(new Config("transformerEmrConnection.bootstrapActionSource", BootstrapActionSource.IN_S3));
      configs.add(new Config("transformerEmrConnection.bootstrapActions", new ArrayList()));
      configs.add(new Config("transformerEmrConnection.bootstrapActionScripts", new ArrayList()));
   }

   private void upgradeV23ToV24(List configs) {
      configs.add(new Config("databricksConfig.initScriptsContents", new ArrayList()));
   }

   private void upgradeV24ToV25(List configs) {
      configs.add(new Config("databricksConfig.clusterLabels", new ArrayList()));
   }

   private void upgradeV25ToV26(List configs) {
      configs.add(new Config("connectionString", null));
      configs.add(new Config("username", null));
      configs.add(new Config("privateKey", null));
      configs.add(new Config("db", null));
      configs.add(new Config("warehouse", null));
      configs.add(new Config("schema", null));
      configs.add(new Config("udfConfigBeans", new ArrayList()));
   }

   private void upgradeV26ToV27(List configs) {
      configs.add(new Config("sdcEmrConnection.customTags", new ArrayList()));
      configs.add(new Config("transformerEmrConnection.customTags", new ArrayList()));
   }

   private void upgradeV27ToV28(List configs) {
      String livyBaseUrlHD = "https://localhost/livy/";
      String livyBaseUrlBDC = "https://localhost:30443/gateway/default/livy/v1/";
      Config configCluster = UpgraderUtils.getConfigWithName(configs, "clusterConfig.clusterType");
      Config configEndpoint = UpgraderUtils.getConfigWithName(configs, "livyConfig.baseUrl");
      if (configCluster != null && configEndpoint != null) {
         if (configCluster.getValue().equals("SQL_SERVER_BIG_DATA_CLUSTER")) {
            livyBaseUrlBDC = (String)configEndpoint.getValue();
         } else if (configCluster.getValue().equals("AZURE_HD_INSIGHT")) {
            livyBaseUrlHD = (String)configEndpoint.getValue();
         }
      }

      configs.add(new Config("livyConfig.baseUrlBDC", livyBaseUrlBDC));
      configs.add(new Config("livyConfig.baseUrlHD", livyBaseUrlHD));
      UpgraderUtils.getAndRemoveConfigWithName(configs, "livyConfig.baseUrl");
   }

   private void upgradeV28ToV29(List configs) {
      configs.add(new Config("snowparkLoginType", "PRIVATE_KEY"));
      configs.add(new Config("password", null));
   }

   private void upgradeV29ToV30(List configs) {
      configs.add(new Config("snowparkUseSecureCredentials", false));
   }

   private void upgradeV30ToV31(List<Config> configs) {
      Set toRemoveNames = Sets.newHashSet(new String[]{"snowparkUseSecureCredentials", "username", "snowparkLoginType", "password", "privateKey"});
      configs.removeIf((next) -> {
         return toRemoveNames.contains(next.getName());
      });
   }

   private void upgradeV31ToV32(List configs) {
      Config udfConfigBeans = UpgraderUtils.getAndRemoveConfigWithName(configs, "udfConfigBeans");
      if (udfConfigBeans.getValue() == null) {
         configs.add(new Config("udfConfigBeans", new ArrayList()));
      } else {
         configs.add(udfConfigBeans);
      }

   }

   private void upgradeV32ToV33(List configs) {
      configs.add(new Config("role", null));
   }

   private void upgradeV33ToV34(List configs) {
      configs.add(new Config("cdeConfig.apiUrl", ""));
      configs.add(new Config("cdeConfig.resource", ""));
      configs.add(new Config("cdeConfig.resourceFilePrefix", "streamsets"));
      configs.add(new Config("cdeConfig.authTokenUrl", ""));
      configs.add(new Config("cdeConfig.workloadUser", ""));
      configs.add(new Config("cdeConfig.workloadPassword", ""));
   }

   private void upgradeV34ToV35(List configs) {
      configs.add(new Config("sdcEmrConnection.retryPolicyConfig.maxErrorRetry", 3));
      configs.add(new Config("sdcEmrConnection.retryPolicyConfig.baseDelay", 100));
      configs.add(new Config("sdcEmrConnection.retryPolicyConfig.throttledBaseDelay", 500));
      configs.add(new Config("sdcEmrConnection.retryPolicyConfig.maxBackoff", 20000));
      configs.add(new Config("transformerEmrConnection.retryPolicyConfig.maxErrorRetry", 3));
      configs.add(new Config("transformerEmrConnection.retryPolicyConfig.baseDelay", 100));
      configs.add(new Config("transformerEmrConnection.retryPolicyConfig.throttledBaseDelay", 500));
      configs.add(new Config("transformerEmrConnection.retryPolicyConfig.maxBackoff", 20000));
   }

   private void upgradeV35ToV36(List configs) {
      configs.add(new Config("transformerEMRConfig.executionRole", ""));
   }

   private static void moveCommonEMRConfigsToConnection(List configs, String currentConfigFieldName, String connectionFieldName, AWSCredentialMode authenticationMode) {
      UpgraderUtils.moveAllTo(configs, new String[]{currentConfigFieldName + ".userRegion", connectionFieldName + ".region", currentConfigFieldName + ".userRegionCustom", connectionFieldName + ".customRegion", currentConfigFieldName + ".accessKey", connectionFieldName + ".awsConfig.awsAccessKeyId", currentConfigFieldName + ".secretKey", connectionFieldName + ".awsConfig.awsSecretAccessKey", currentConfigFieldName + ".s3StagingUri", connectionFieldName + ".s3StagingUri", currentConfigFieldName + ".provisionNewCluster", connectionFieldName + ".provisionNewCluster", currentConfigFieldName + ".clusterId", connectionFieldName + ".clusterId", currentConfigFieldName + ".clusterPrefix", connectionFieldName + ".clusterPrefix", currentConfigFieldName + ".terminateCluster", connectionFieldName + ".terminateCluster", currentConfigFieldName + ".loggingEnabled", connectionFieldName + ".loggingEnabled", currentConfigFieldName + ".s3LogUri", connectionFieldName + ".s3LogUri", currentConfigFieldName + ".serviceRole", connectionFieldName + ".serviceRole", currentConfigFieldName + ".jobFlowRole", connectionFieldName + ".jobFlowRole", currentConfigFieldName + ".visibleToAllUsers", connectionFieldName + ".visibleToAllUsers", currentConfigFieldName + ".ec2SubnetId", connectionFieldName + ".ec2SubnetId", currentConfigFieldName + ".masterSecurityGroup", connectionFieldName + ".masterSecurityGroup", currentConfigFieldName + ".slaveSecurityGroup", connectionFieldName + ".slaveSecurityGroup", currentConfigFieldName + ".serviceAccessSecurityGroup", connectionFieldName + ".serviceAccessSecurityGroup", currentConfigFieldName + ".instanceCount", connectionFieldName + ".instanceCount", currentConfigFieldName + ".masterInstanceType", connectionFieldName + ".masterInstanceType", currentConfigFieldName + ".masterInstanceTypeCustom", connectionFieldName + ".masterInstanceTypeCustom", currentConfigFieldName + ".slaveInstanceType", connectionFieldName + ".slaveInstanceType", currentConfigFieldName + ".slaveInstanceTypeCustom", connectionFieldName + ".slaveInstanceTypeCustom"});
      configs.add(new Config(connectionFieldName + ".awsConfig.credentialMode", authenticationMode));
   }

   private void upgradeV37ToV38(List configs) {
      this.addEmrServerlessConfigs(configs);
   }

   private void addEmrServerlessConfigs(List configs) {
      configs.add(new Config("emrServerlessConnectionSelection", "MANUAL"));
      addEmrServerlessConfig(configs, "awsConfig.credentialMode", AWSCredentialMode.WITH_CREDENTIALS);
      addEmrServerlessConfig(configs, "awsConfig.awsAccessKeyId", null);
      addEmrServerlessConfig(configs, "awsConfig.awsSecretAccessKey", null);
      addEmrServerlessConfig(configs, "awsConfig.isAssumeRole", false);
      addEmrServerlessConfig(configs, "awsConfig.roleARN", "arn:aws:iam::<account-id>:role/role-name");
      addEmrServerlessConfig(configs, "awsConfig.roleSessionName", null);
      addEmrServerlessConfig(configs, "awsConfig.sessionDuration", 3600);
      addEmrServerlessConfig(configs, "awsConfig.setSessionTags", true);
      addEmrServerlessConfig(configs, "region", "US_WEST_2");
      addEmrServerlessConfig(configs, "customRegion", null);
      addEmrServerlessConfig(configs, "s3StagingUri", null);
      addEmrServerlessConfig(configs, "createNewApplication", false);
      addEmrServerlessConfig(configs, "applicationId", null);
      addEmrServerlessConfig(configs, "runtimeRoleArn", "arn:aws:iam::<account-id>:role/role-name");
      addEmrServerlessConfig(configs, "emrVersion", "emr-6.8.0");
      addEmrServerlessConfig(configs, "applicationPrefix", null);
      addEmrServerlessConfig(configs, "stopApplication", null);
      addEmrServerlessConfig(configs, "subnetIds", new ArrayList());
      addEmrServerlessConfig(configs, "securityGroupIds", new ArrayList());
      addEmrServerlessConfig(configs, "maximumCpu", 400);
      addEmrServerlessConfig(configs, "maximumMemory", 3000);
      addEmrServerlessConfig(configs, "maximumDisk", 20000);
      addEmrServerlessConfig(configs, "loggingEnabled", true);
      addEmrServerlessConfig(configs, "s3LogUri", null);
      addEmrServerlessConfig(configs, "customTags", new ArrayList());
      addEmrServerlessConfig(configs, "retryPolicyConfig.maxErrorRetry", 3);
      addEmrServerlessConfig(configs, "retryPolicyConfig.baseDelay", 100);
      addEmrServerlessConfig(configs, "retryPolicyConfig.throttledBaseDelay", 500);
      addEmrServerlessConfig(configs, "retryPolicyConfig.maxBackoff", 20000);
   }

   private static void addEmrServerlessConfig(List configs, String key, Object value) {
      configs.add(new Config("emrServerlessConnection." + key, value));
   }
}
