package com.streamsets.pipeline.stage.destination.mapreduce.config;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.converter.AvroParquetConfig;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.destination.mapreduce.Groups;
import com.streamsets.pipeline.stage.destination.mapreduce.MapReduceErrors;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionCommonConfig;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroorc.AvroOrcConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

public class JobConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Job Name",
      description = "Name that will be used for naming the executed mapreduce job.",
      defaultValue = "SDC MapReduceJob",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "JOB"
   )
   public String jobName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Job Type",
      description = "Type of job that will be executed.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "JOB"
   )
   @ValueChooserModel(JobTypeChooserValues.class)
   public JobType jobType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Custom JobCreator",
      description = "Custom class implementing JobCreator interface.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      dependsOn = "jobType",
      triggeredByValue = {"CUSTOM"}
   )
   public String customJobCreator;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Job Configuration",
      description = "Specific configuration options for each job, evaluation expressions are allowed here.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public Map<String, String> jobConfigs;
   @ConfigDefBean
   public AvroConversionCommonConfig avroConversionCommonConfig;
   @ConfigDefBean
   public AvroParquetConfig avroParquetConfig;
   @ConfigDefBean
   public AvroOrcConfig avroOrcConfig;
   private Class jobCreator;

   public Class getJobCreator() {
      return this.jobCreator;
   }

   public List init(Stage.Context context, String prefix) {
      List issues = new ArrayList();
      Joiner joiner = Joiner.on(".");
      String creatorClassName = this.jobType == JobType.CUSTOM ? this.customJobCreator : this.jobType.getKlass();

      Class creator;
      try {
         creator = Class.forName(creatorClassName);
      } catch (ClassNotFoundException var8) {
         issues.add(context.createConfigIssue(Groups.JOB.name(), joiner.join(prefix, "customJobCreator", new Object[0]), MapReduceErrors.MAPREDUCE_0001, new Object[]{creatorClassName}));
         return issues;
      }

      if (!Callable.class.isAssignableFrom(creator)) {
         issues.add(context.createConfigIssue(Groups.JOB.name(), joiner.join(prefix, "customJobCreator", new Object[0]), MapReduceErrors.MAPREDUCE_0004, new Object[]{creatorClassName}));
         return issues;
      } else {
         this.jobCreator = creator;
         return issues;
      }
   }
}
