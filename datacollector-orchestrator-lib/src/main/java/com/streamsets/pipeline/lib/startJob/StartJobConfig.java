package com.streamsets.pipeline.lib.startJob;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.config.ControlHubConfig;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.ArrayList;
import java.util.List;

public class StartJobConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Task Name",
      description = "Task name to use in the generated record. Must be unique within the pipeline.",
      displayPosition = 5,
      displayMode = DisplayMode.BASIC,
      group = "JOB"
   )
   public String taskName;
   @ConfigDefBean(
      groups = {"JOB", "CREDENTIALS", "HTTP", "PROXY", "TLS", "LOGGING"}
   )
   public ControlHubConfig controlHubConfig = new ControlHubConfig();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Job Inherit Permissions",
      description = "When enabled, job instances inherit permissions assigned to the job template",
      defaultValue = "false",
      displayPosition = 11,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "jobTemplate",
      triggeredByValue = {"true"}
   )
   public boolean jobInheritPermissions = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Job Template",
      description = "Start one or more instances of a job template in parallel",
      defaultValue = "false",
      displayPosition = 11,
      displayMode = DisplayMode.BASIC,
      group = "JOB"
   )
   public boolean jobTemplate = false;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Job Template ID",
      description = "ID of the job template to start",
      displayPosition = 12,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "jobTemplate",
      triggeredByValue = {"true"}
   )
   public String templateJobId = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Instance Name Suffix",
      defaultValue = "COUNTER",
      description = "Method to generate the suffix to uniquely name job instances",
      displayPosition = 13,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "jobTemplate",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(InstanceNameSuffixChooserValues.class)
   public InstanceNameSuffix instanceNameSuffix;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Parameter Name",
      description = "Name of the parameter",
      displayPosition = 14,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "instanceNameSuffix",
      triggeredByValue = {"PARAM_VALUE"}
   )
   public String parameterName;
   @ConfigDef(
      required = false,
      defaultValue = "[]",
      type = Type.TEXT,
      label = "Job Instance Runtime Parameters",
      description = "Runtime parameters and values for each job instance",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "jobTemplate",
      triggeredByValue = {"true"}
   )
   public String runtimeParametersList;
   @ConfigDef(
      label = "Jobs",
      required = true,
      type = Type.MODEL,
      description = "Jobs to start in parallel",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "jobTemplate",
      triggeredByValue = {"false"}
   )
   @ListBeanModel
   public List jobIdConfigList;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Reset Origin",
      description = "Reset the origin before starting the job",
      defaultValue = "false",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "jobTemplate",
      triggeredByValue = {"false"}
   )
   public boolean resetOrigin;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Run in Background",
      description = "Run started jobs in the background and pass the record downstream immediately. When not enabled, the record passes downstream after all started jobs finish.",
      defaultValue = "false",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "JOB"
   )
   public boolean runInBackground;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      label = "Status Check Interval",
      description = "Milliseconds to wait between job status checks",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "JOB",
      min = 0L,
      max = 2147483647L,
      dependsOn = "runInBackground",
      triggeredByValue = {"false"}
   )
   public int waitTime;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Delete from Job Instances List when Completed",
      defaultValue = "false",
      description = "Deletes the job instance from the Job Instances page when the job instance run stops. Only available for DataOps Platform.",
      displayPosition = 31,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "jobTemplate",
      triggeredByValue = {"true"}
   )
   public boolean deleteAfterCompletion;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Attach Instances to Template",
      defaultValue = "true",
      description = "Considers all job instances run from the template to be children of the template. Attached job instances display in the run history for the job template. Only available for DataOps Platform.",
      displayPosition = 32,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "jobTemplate",
      triggeredByValue = {"true"}
   )
   public boolean attachToTemplate;

   public StartJobConfig() {
      this.instanceNameSuffix = InstanceNameSuffix.COUNTER;
      this.parameterName = "";
      this.jobIdConfigList = new ArrayList();
      this.resetOrigin = false;
      this.runInBackground = false;
      this.deleteAfterCompletion = false;
      this.attachToTemplate = true;
   }
}
