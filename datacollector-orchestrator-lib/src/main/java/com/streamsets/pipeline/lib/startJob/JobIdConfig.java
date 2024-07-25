package com.streamsets.pipeline.lib.startJob;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;

public class JobIdConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Identifier Type",
      defaultValue = "ID",
      displayPosition = 15,
      group = "JOB"
   )
   @ValueChooserModel(JobIdTypeChooserValues.class)
   public JobIdType jobIdType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Search Mode",
      description = "Returns jobs whose names match the specified text. Specify whether the text is the exact job name or the start of the job name",
      defaultValue = "STARTS_WITH",
      displayPosition = 17,
      dependsOn = "jobIdType",
      triggeredByValue = {"NAME"},
      group = "JOB"
   )
   @ValueChooserModel(SearchModeChooserValues.class)
   public SearchMode searchMode;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Identifier",
      description = "ID or name of the job to start",
      displayPosition = 20,
      group = "JOB",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String jobId;
   @ConfigDef(
      required = false,
      defaultValue = "",
      type = Type.TEXT,
      label = "Runtime Parameters",
      description = "Runtime parameters to pass to the job",
      displayPosition = 30,
      group = "JOB",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String runtimeParameters;
   @ConfigDef(
      required = false,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Replace Existing",
      description = "Replaces all parameters defined in the job with the specified parameters",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public boolean propagateRuntimeParameters;

   public JobIdConfig() {
      this.jobIdType = JobIdType.ID;
      this.searchMode = SearchMode.STARTS_WITH;
      this.jobId = "";
      this.propagateRuntimeParameters = true;
   }
}
