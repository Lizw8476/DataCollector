package com.streamsets.pipeline.lib;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.client.model.PipelineStateJson.StatusEnum;
import java.util.List;

public class Constants {
   public static final String X_USER_AUTH_TOKEN = "X-SS-User-Auth-Token";
   public static final String ORCHESTRATOR_TASKS_FIELD_NAME = "orchestratorTasks";
   public static final String ORCHESTRATOR_TASKS_FIELD_PATH = "/orchestratorTasks";
   public static final String JOB_ID_FIELD = "jobId";
   public static final String JOB_IDS_FIELD = "jobIds";
   public static final String JOB_RESULTS_FIELD = "jobResults";
   public static final String JOB_STATUS_FIELD = "jobStatus";
   public static final String JOB_STATUS_COLOR_FIELD = "jobStatusColor";
   public static final String JOB_METRICS_FIELD = "jobMetrics";
   public static final String PIPELINE_ID_FIELD = "pipelineId";
   public static final String PIPELINE_TITLE_FIELD = "pipelineTitle";
   public static final String PIPELINE_IDS_FIELD = "pipelineIds";
   public static final String PIPELINE_RESULTS_FIELD = "pipelineResults";
   public static final String PIPELINE_STATUS_FIELD = "pipelineStatus";
   public static final String PIPELINE_STATUS_MESSAGE_FIELD = "pipelineStatusMessage";
   public static final String PIPELINE_METRICS_FIELD = "pipelineMetrics";
   public static final String COMMITTED_OFFSET_STR = "committedOffsetsStr";
   public static final String TEMPLATE_JOB_INSTANCES_FIELD = "templateJobInstances";
   public static final String TEMPLATE_JOB_ID_FIELD = "templateJobId";
   public static final String STARTED_SUCCESSFULLY_FIELD = "startedSuccessfully";
   public static final String FINISHED_SUCCESSFULLY_FIELD = "finishedSuccessfully";
   public static final String ERROR_MESSAGE_FIELD = "errorMessage";
   public static final String SUCCESS_FIELD = "success";
   public static final String PLATFORM_MIN_VERSION = "4.0.0";
   public static final String JOB_TEMPLATE_EXTRA_PARAMETERS_MIN_VERSION = "4.0.0";
   public static final String SCH_START_JOB_SEARCH_OP_MIN_VERSION = "3.24.0";
   public static final String MAX_LEGACY_CONTROL_HUB_VERSION_PROPERTY = "com.streamsets.component.controlhub.api.maxLegacyControlHubVersion";
   public static final String MAX_LEGACY_CONTROL_HUB_VERSION_DEFAULT = "3.23.0";
   public static final String MAX_START_JOBS_PROPERTY = "com.streamsets.component.controlhub.api.maxStartJobs";
   public static final int MAX_START_JOBS_DEFAULT = 32;
   public static final String JOB_ACTIVATING_STATE = "ACTIVATING";
   public static final List JOB_SUCCESS_STATES = ImmutableList.of("INACTIVE");
   public static final List JOB_ERROR_STATES = ImmutableList.of("ACTIVATION_ERROR", "INACTIVE_ERROR");
   public static final String JOB_STATUS_COLOR_RED = "RED";
   public static final String REV = "0";
   public static final List PIPELINE_SUCCESS_STATES;
   public static final List PIPELINE_ERROR_STATES;

   private Constants() {
   }

   static {
      PIPELINE_SUCCESS_STATES = ImmutableList.of(StatusEnum.STOPPED, StatusEnum.FINISHED);
      PIPELINE_ERROR_STATES = ImmutableList.of(StatusEnum.START_ERROR, StatusEnum.RUN_ERROR, StatusEnum.STOP_ERROR, StatusEnum.DISCONNECTED);
   }
}
