package com.streamsets.pipeline.lib.startPipeline;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;

public class PipelineIdConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Pipeline ID Type",
      defaultValue = "ID",
      displayPosition = 15,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   @ValueChooserModel(PipelineIdTypeChooserValues.class)
   public PipelineIdType pipelineIdType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Pipeline ID",
      description = "ID of the pipeline to start",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String pipelineId;
   @ConfigDef(
      required = false,
      defaultValue = "",
      type = Type.TEXT,
      label = "Runtime Parameters",
      description = "Runtime parameters to pass to the pipeline",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String runtimeParameters;
   @ConfigDef(
      required = false,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Replace Existing",
      description = "Replaces all parameters defined in the pipeline with the specified parameters",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "JOB",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public boolean propagateRuntimeParameters;

   public PipelineIdConfig() {
      this.pipelineIdType = PipelineIdType.ID;
      this.pipelineId = "";
      this.propagateRuntimeParameters = true;
   }
}
