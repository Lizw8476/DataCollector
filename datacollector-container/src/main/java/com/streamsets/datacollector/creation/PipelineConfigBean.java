package com.streamsets.datacollector.creation;

import com.streamsets.datacollector.config.*;
import com.streamsets.datacollector.creation.explorer.SnowflakeExplorerLoader;
import com.streamsets.datacollector.creation.explorer.SnowflakeExplorerSchema;
import com.streamsets.datacollector.creation.explorer.SnowflakeExplorerSearcher;
import com.streamsets.datacollector.creation.udf.UDFConfigBean;
import com.streamsets.pipeline.api.CompositeConfigDef;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.ExplorerConfigDef;
import com.streamsets.pipeline.api.ExplorerStageDef;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.CompositeConfigDef.Config;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.ExplorerConfigDef.Binding;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.googlecloud.DataProcCredentialsConfig;
import com.streamsets.pipeline.lib.googlecloud.GoogleCloudConfig;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnection;
import com.streamsets.pipeline.stage.common.emr.EMRServerlessConnection;
import com.streamsets.transformer.config.AmazonEMRConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

@GenerateResourceBundle
@StageDef(
   version = 42,
   label = "Pipeline",
   upgrader = PipelineConfigUpgrader.class,
   upgraderDef = "upgrader/PipelineConfigBeanUpgrader.yaml",
   onlineHelpRefUrl = "not applicable",
   explorers = {@ExplorerStageDef(
   type = "snowflake",
   schema = SnowflakeExplorerSchema.class,
   loader = SnowflakeExplorerLoader.class,
   searcher = SnowflakeExplorerSearcher.class
)}
)
@HideConfigs({"sdcEmrConnection.awsConfig.isAssumeRole", "sdcEmrConnection.defineBootstrapActions", "sdcEmrConnection.bootstrapActionSource", "sdcEmrConnection.bootstrapActions", "sdcEmrConnection.bootstrapActionScripts", "sdcEmrConnection.sshEc2KeyId", "sdcEmrConnection.retryPolicyConfig.maxErrorRetry", "sdcEmrConnection.retryPolicyConfig.baseDelay", "sdcEmrConnection.retryPolicyConfig.throttledBaseDelay", "sdcEmrConnection.retryPolicyConfig.maxBackoff"})
@ConfigGroups(PipelineGroups.class)
public class PipelineConfigBean implements Stage {
   public static final int VERSION = 42;
   public static final String DEFAULT_STATS_AGGREGATOR_LIBRARY_NAME = "streamsets-datacollector-basic-lib";
   public static final String DEFAULT_STATS_AGGREGATOR_STAGE_NAME = "com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget";
   public static final String DEFAULT_STATS_AGGREGATOR_STAGE_VERSION = "1";
   public static final String STATS_DPM_DIRECTLY_TARGET = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1";
   public static final String STREAMING_STATS_AGGREGATOR_LIBRARY_NAME = "streamsets-spark-basic-lib";
   public static final String STREAMING_STATS_DPM_DIRECTLY_TARGET = "streamsets-spark-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1";
   public static final String STATS_AGGREGATOR_DEFAULT = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsNullDTarget::1";
   public static final String TRASH_LIBRARY_NAME = "streamsets-datacollector-basic-lib";
   public static final String TRASH_STAGE_NAME = "com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget";
   public static final String TRASH_STAGE_VERSION = "1";
   private static final String TRASH_TARGET = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget::1";
   public static final String DEFAULT_TEST_ORIGIN_LIBRARY_NAME = "streamsets-datacollector-dev-lib";
   public static final String DEFAULT_TEST_ORIGIN_STAGE_NAME = "com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource";
   public static final String DEFAULT_TEST_ORIGIN_STAGE_VERSION = "3";
   public static final String RAW_DATA_ORIGIN = "streamsets-datacollector-dev-lib::com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource::3";
   public static final String EDGE_HTTP_URL_DEFAULT = "http://localhost:18633";
   public static final String DEFAULT_PREPROCESS_SCRIPT = "/*\nThe following script define a method\nthat increments an integer by 1 \nand registers it as a UDF with \nthe SparkSession, which can be accessed\nusing the variable named \"spark\":\ndef inc(i: Integer): Integer = {\n  i + 1\n}\nspark.udf.register (\"inc\", inc _)\n\n*/";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Execution Mode",
      defaultValue = "STANDALONE",
      displayMode = DisplayMode.BASIC,
      displayPosition = 10
   )
   @ValueChooserModel(ExecutionModeChooserValues.class)
   public ExecutionMode executionMode;
   @ConfigDef(
      required = true,
      defaultValue = "false",
      type = Type.RUNTIME,
      label = "Use Snowflake Connection",
      displayPosition = 14,
      dependsOn = "executionMode",
      triggeredByValue = {"SNOWPARK"}
   )
   public String useSnowflakeConnection;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "useSnowflakeConnection",
   triggeredByValues = {"true"}
)}
   )
   public SnowflakeCommonConfig snowflakeCommonConfig;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Snowflake URL",
      defaultValue = "",
      displayPosition = 20,
      dependsOn = "useSnowflakeConnection",
      triggeredByValue = {"false"},
      requiredForExplorerLoad = true
   )
   public String connectionString;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Role",
      defaultValue = "",
      displayPosition = 28,
      dependsOn = "useSnowflakeConnection",
      triggeredByValue = {"false"},
      useForExplorerLoad = true,
      explorer = @ExplorerConfigDef(
   explorerId = "role",
   explorerType = "snowflake",
   nextExplorer = "warehouse",
   binding = Binding.DRIVER,
   schemaElement = "role"
)
   )
   public String role;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Warehouse",
      defaultValue = "",
      displayPosition = 30,
      dependsOn = "useSnowflakeConnection",
      triggeredByValue = {"false"},
      explorer = @ExplorerConfigDef(
   explorerId = "warehouse",
   explorerType = "snowflake",
   nextExplorer = "dbAndSchema",
   binding = Binding.DRIVER,
   schemaElement = "warehouse"
)
   )
   public String warehouse;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Database",
      defaultValue = "",
      displayPosition = 35,
      dependsOn = "useSnowflakeConnection",
      triggeredByValue = {"false"},
      explorer = @ExplorerConfigDef(
   explorerId = "dbAndSchema",
   explorerType = "snowflake",
   description = "Database and Schema",
   binding = Binding.DRIVER_PARENT,
   schemaElement = "database"
)
   )
   public String db;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Schema",
      defaultValue = "",
      displayPosition = 40,
      dependsOn = "useSnowflakeConnection",
      triggeredByValue = {"false"},
      explorer = @ExplorerConfigDef(
   explorerId = "dbAndSchema",
   explorerType = "snowflake",
   description = "Database and Schema",
   binding = Binding.DRIVER,
   schemaElement = "schema"
)
   )
   public String schema;
   @CompositeConfigDef(
      label = "Pipeline Working Schema",
      description = "Overwrite Database and Schema",
      displayPosition = 41,
      configs = {@Config(
   name = "db",
   separator = "."
), @Config(
   name = "schema"
)}
   )
   public Void cSchema;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Data Collector Edge URL",
      defaultValue = "http://localhost:18633",
      displayPosition = 15,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"EDGE"}
   )
   public String edgeHttpUrl = "http://localhost:18633";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "AT_LEAST_ONCE",
      label = "Delivery Guarantee",
      displayPosition = 20,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EDGE", "EMR_BATCH"}
   )
   @ValueChooserModel(DeliveryGuaranteeChooserValues.class)
   public DeliveryGuarantee deliveryGuarantee;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Test Origin",
      description = "Stage used for testing in preview mode.",
      defaultValue = "streamsets-datacollector-dev-lib::com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource::3",
      displayPosition = 21,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EDGE", "EMR_BATCH"}
   )
   @ValueChooserModel(PipelineTestStageChooserValues.class)
   public String testOriginStage;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Start Event",
      description = "Stage that should handle pipeline start event.",
      defaultValue = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget::1",
      displayPosition = 23,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE"}
   )
   @ValueChooserModel(PipelineLifecycleStageChooserValues.class)
   public String startEventStage;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Stop Event",
      description = "Stage that should handle pipeline stop event.",
      defaultValue = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget::1",
      displayPosition = 26,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE"}
   )
   @ValueChooserModel(PipelineLifecycleStageChooserValues.class)
   public String stopEventStage;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Retry Pipeline on Error",
      displayPosition = 30,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "BATCH", "STREAMING"}
   )
   public boolean shouldRetry;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "3",
      label = "Retry Attempts",
      description = "Max number of retries. -1 indicates unlimited retries. The wait time between retries starts at 15 seconds and doubles for each attempt until reaching 5 minutes.",
      displayPosition = 31,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"BATCH", "STREAMING"}
), @Dependency(
   configName = "shouldRetry",
   triggeredByValues = {"true"}
)}
   )
   public int transformerRetryAttempts;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "2000",
      label = "Trigger Interval (millis)",
      description = "Time interval between generation of batches",
      min = 1L,
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"STREAMING"}
)},
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 35
   )
   public long triggerInterval = 1L;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Retry Attempts",
      description = "Max no of retries. To retry indefinitely, use -1. The wait time between retries starts at 15 seconds and doubles until reaching 5 minutes.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 30,
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING"}
), @Dependency(
   configName = "shouldRetry",
   triggeredByValues = {"true"}
)}
   )
   public int retryAttempts;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable Ludicrous Mode",
      description = "Ludicrous mode may significantly improve performance, but metrics will be limited",
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"BATCH", "STREAMING"}
)},
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 40
   )
   public boolean ludicrousMode;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Advanced Error Handling",
      description = "Reports the record that generates an error, when possible. Supported in single-origin pipelines",
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"BATCH", "STREAMING"}
)},
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 60
   )
   public boolean advancedErrorHandling;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[\"RUN_ERROR\", \"STOPPED\", \"FINISHED\"]",
      label = "Notify on Pipeline State Changes",
      description = "Notifies via email when pipeline gets to the specified states",
      displayPosition = 75,
      group = "NOTIFICATIONS",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "BATCH", "STREAMING"}
   )
   @MultiValueChooserModel(PipelineStateChooserValues.class)
   public List<PipelineState> notifyOnStates;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      defaultValue = "[]",
      label = "Email IDs",
      description = "Email Addresses",
      displayPosition = 76,
      group = "NOTIFICATIONS",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "BATCH", "STREAMING"}
   )
   public List<String> emailIDs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "FULL_ERROR_INFORMATION",
      label = "Error Information Level",
      description = "Level of detail added to email notifications triggered by errors",
      displayPosition = 100,
      group = "NOTIFICATIONS",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "BATCH", "STREAMING"}
   )
   @ValueChooserModel(ErrorInformationLevelValueChooser.class)
   public ErrorInformationLevel errorInformationLevel;
   @ConfigDef(
      required = false,
      defaultValue = "{}",
      type = Type.MAP,
      label = "Parameters",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "PARAMETERS"
   )
   public Map<String, Object>  constants;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Error Records",
      displayPosition = 90,
      defaultValue = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget::1",
      group = "BAD_RECORDS",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EDGE", "EMR_BATCH"}
   )
   @ValueChooserModel(ErrorHandlingChooserValues.class)
   public String badRecordsHandling = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget::1";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ORIGINAL_RECORD",
      label = "Error Record Policy",
      description = "Determines which variation of the record is sent to error.",
      displayPosition = 93,
      group = "BAD_RECORDS",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EDGE", "EMR_BATCH"}
   )
   @ValueChooserModel(ErrorRecordPolicyChooserValues.class)
   public ErrorRecordPolicy errorRecordPolicy;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Statistics Aggregator",
      defaultValue = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1",
      displayPosition = 95,
      group = "STATS",
      dependsOn = "executionMode",
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EDGE", "EMR_BATCH", "BATCH", "STREAMING"}
   )
   @ValueChooserModel(StatsTargetChooserValues.class)
   public String statsAggregatorStage;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Worker Count",
      description = "Number of workers. 0 to start as many workers as Kafka partitions for topic.",
      defaultValue = "0",
      min = 0L,
      displayPosition = 100,
      group = "CLUSTER",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"CLUSTER_YARN_STREAMING"}
   )
   public long workerCount;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Worker Memory (MB)",
      defaultValue = "2048",
      displayPosition = 150,
      group = "CLUSTER",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EMR_BATCH"}
   )
   public long clusterSlaveMemory;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Worker Java Options",
      defaultValue = "-Dlog4j.debug",
      description = "Add properties as needed. Changes to default settings are not recommended.",
      displayPosition = 110,
      group = "CLUSTER",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "EMR_BATCH"}
   )
   public String clusterSlaveJavaOpts;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "{}",
      label = "Launcher ENV",
      description = "Sets additional environment variables for the cluster launcher",
      displayPosition = 120,
      group = "CLUSTER",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"CLUSTER_BATCH", "CLUSTER_YARN_STREAMING"}
   )
   public Map<String, String> clusterLauncherEnv;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "INFO",
      label = "Log Level",
      description = "Log level to use for the launched application",
      displayPosition = 140,
      group = "CLUSTER",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"EMR_BATCH", "BATCH", "STREAMING"}
   )
   @ValueChooserModel(LogLevelChooserValues.class)
   public LogLevel logLevel;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Rate Limit (records / sec)",
      description = "Maximum number of records per second that should be accepted into the pipeline. Rate is not limited if this is not set, or is set to 0",
      displayPosition = 180,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING"}
   )
   public long rateLimit;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Max Runners",
      description = "Maximum number of runners that should be created for this pipeline. Use 0 to not impose limit.",
      min = 0L,
      displayPosition = 190,
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING"}
   )
   public int maxRunners;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "60",
      label = "Runner Idle Time (sec)",
      description = "When pipeline runners are idle for at least this time, run an empty batch through the runner to process any events or other time-driven functionality. Value -1 will disable this functionality completely.",
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"STANDALONE"}
)},
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 200
   )
   public long runnerIdleTIme;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Create Failure Snapshot",
      description = "Attempts to create a partial snapshot with unprocessed records if the pipeline fails",
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"STANDALONE"}
)},
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 205
   )
   public boolean shouldCreateFailureSnapshot;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Webhooks",
      description = "Webhooks",
      displayPosition = 210,
      group = "NOTIFICATIONS",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"STANDALONE", "CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "BATCH", "STREAMING"}
   )
   @ListBeanModel
   public List<WebhookCommonConfig> webhookConfigs;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      defaultValue = "{}",
      label = "Extra Spark Configuration",
      description = "Additional Spark Configuration to pass to the spark-submit script, the parameters will be passed as --conf <key>=<value>",
      displayPosition = 220,
      group = "CLUSTER",
      dependsOn = "executionMode",
      triggeredByValue = {"CLUSTER_BATCH", "CLUSTER_YARN_STREAMING", "BATCH", "STREAMING"}
   )
   public Map<String, String> sparkConfigs;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      mode = Mode.SCALA,
      defaultValue = "/*\nThe following script define a method\nthat increments an integer by 1 \nand registers it as a UDF with \nthe SparkSession, which can be accessed\nusing the variable named \"spark\":\ndef inc(i: Integer): Integer = {\n  i + 1\n}\nspark.udf.register (\"inc\", inc _)\n\n*/",
      label = "Preprocessing Script",
      description = "Scala script to run on the driver before starting the pipeline. Can be used to register user defined functions, etc. Use the 'spark' variable to access the Spark session",
      displayPosition = 10,
      group = "ADVANCED",
      dependsOn = "executionMode",
      displayMode = DisplayMode.ADVANCED,
      triggeredByValue = {"BATCH", "STREAMING"}
   )
   public String preprocessScript;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "UDF Configs",
      displayPosition = 20,
      group = "ADVANCED",
      dependsOn = "executionMode",
      triggeredByValue = {"SNOWPARK"},
      displayMode = DisplayMode.ADVANCED,
      defaultValue = "[]"
   )
   @ListBeanModel
   public List<UDFConfigBean> udfConfigBeans;
   @ConfigDefBean
   public ClusterConfig clusterConfig;
   @ConfigDefBean
   public DatabricksConfig databricksConfig;
   @ConfigDefBean
   public LivyConfig livyConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "NOT-IMPLEMENTED-SDC-EMR-CONNECTION",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "CLUSTER",
      displayPosition = -500,
      dependsOn = "executionMode",
      triggeredByValue = {"EMR_BATCH"}
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String sdcEmrConnectionSelection;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "sdcEmrConnectionSelection",
   triggeredByValues = {"MANUAL"}
)},
      groups = {"EMR"}
   )
   public EMRClusterConnection sdcEmrConnection;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Enable Debugging",
      description = "Enable console debugging in EMR",
      group = "EMR",
      displayPosition = 3310,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "executionMode",
   triggeredByValues = {"EMR_BATCH"}
), @Dependency(
   configName = "sdcEmrConnection.emrClusterOption",
   triggeredByValues = {"PROVISION_CLUSTER"}
), @Dependency(
   configName = "sdcEmrConnection.loggingEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean enableEMRDebugging;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AWS_EMR_CLUSTER",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "CLUSTER",
      displayPosition = -600,
      dependsOn = "clusterConfig.clusterType",
      triggeredByValue = {"EMR"}
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String transformerEmrConnectionSelection;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "transformerEmrConnectionSelection",
   triggeredByValues = {"MANUAL"}
)},
      groups = {"CLUSTER"}
   )
   public EMRClusterConnection transformerEmrConnection;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AWS_EMR_SERVERLESS",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "CLUSTER",
      displayPosition = -600,
      dependsOn = "clusterConfig.clusterType",
      triggeredByValue = {"EMR_SERVERLESS"}
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String emrServerlessConnectionSelection;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "emrServerlessConnectionSelection",
   triggeredByValues = {"MANUAL"}
)},
      groups = {"CLUSTER"}
   )
   public EMRServerlessConnection emrServerlessConnection;
   @ConfigDefBean
   public AmazonEMRConfig transformerEMRConfig;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "clusterConfig.clusterType",
   triggeredByValues = {"DATAPROC"}
)},
      groups = {"DATAPROC"}
   )
   public DataProcCredentialsConfig googleCloudCredentialsConfig;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "clusterConfig.clusterType",
   triggeredByValues = {"DATAPROC"}
)}
   )
   public GoogleCloudConfig googleCloudConfig;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "clusterConfig.clusterType",
   triggeredByValues = {"CDE"}
)}
   )
   public CDEConfig cdeConfig;

   public PipelineConfigBean() {
      this.errorRecordPolicy = ErrorRecordPolicy.ORIGINAL_RECORD;
      this.statsAggregatorStage = "streamsets-datacollector-basic-lib::com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget::1";
      this.maxRunners = 0;
      this.runnerIdleTIme = 60L;
      this.webhookConfigs = Collections.emptyList();
      this.udfConfigBeans = new ArrayList();
      this.clusterConfig = new ClusterConfig();
      this.sdcEmrConnectionSelection = "MANUAL";
      this.transformerEmrConnectionSelection = "MANUAL";
      this.emrServerlessConnectionSelection = "MANUAL";
      this.googleCloudCredentialsConfig = new DataProcCredentialsConfig();
   }

   public List init(Stage.Info info, Stage.Context context) {
      return Collections.emptyList();
   }

   public void destroy() {
   }

   public String getRole() {
      if (this.isUseSnowflakeConnection()) {
         SnowflakeConnection snowflakeConnection = this.snowflakeCommonConfig.snowflakeConnection;
         String overrideRole = this.snowflakeCommonConfig.overrideRole;
         return StringUtils.isBlank(overrideRole) ? snowflakeConnection.getRoleName() : overrideRole;
      } else {
         return this.role;
      }
   }

   public String getWarehouse() {
      if (this.isUseSnowflakeConnection()) {
         SnowflakeConnection snowflakeConnection = this.snowflakeCommonConfig.snowflakeConnection;
         String overrideWarehouse = this.snowflakeCommonConfig.overrideWarehouse;
         return StringUtils.isBlank(overrideWarehouse) ? snowflakeConnection.warehouse : overrideWarehouse;
      } else {
         return this.warehouse;
      }
   }

   public String getDb() {
      if (this.isUseSnowflakeConnection()) {
         SnowflakeConnection snowflakeConnection = this.snowflakeCommonConfig.snowflakeConnection;
         String overrideDb = this.snowflakeCommonConfig.overrideDb;
         return StringUtils.isBlank(overrideDb) ? snowflakeConnection.database : overrideDb;
      } else {
         return this.db;
      }
   }

   public String getSchema() {
      if (this.isUseSnowflakeConnection()) {
         SnowflakeConnection snowflakeConnection = this.snowflakeCommonConfig.snowflakeConnection;
         String overrideSchema = this.snowflakeCommonConfig.overrideSchema;
         return StringUtils.isBlank(overrideSchema) ? snowflakeConnection.schema : overrideSchema;
      } else {
         return this.schema;
      }
   }

   public boolean isUseSnowflakeConnection() {
      return Boolean.parseBoolean(this.useSnowflakeConnection);
   }
}
