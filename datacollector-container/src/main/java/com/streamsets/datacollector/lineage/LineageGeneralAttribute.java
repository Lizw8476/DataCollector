package com.streamsets.datacollector.lineage;

import com.streamsets.pipeline.api.Label;

public enum LineageGeneralAttribute implements Label {
   EVENT_TYPE("eventType"),
   PIPELINE_TITLE("title"),
   PIPELINE_ID("Id"),
   PIPELINE_USER("user"),
   PIPELINE_VERSION("pipeline_version"),
   PIPELINE_LABELS("labels"),
   PIPELINE_PARAMETERS("pipeline_parameters"),
   PIPELINE_DESCRIPTION("description"),
   TIME_STAMP("timeStamp"),
   PIPELINE_START_TIME("pipelineStartTime"),
   SDC_ID("Sdc_Id"),
   PERMALINK("permaLink"),
   STAGE_NAME("stageName");

   private String label;

   private LineageGeneralAttribute(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LineageGeneralAttribute[] $values() {
      return new LineageGeneralAttribute[]{EVENT_TYPE, PIPELINE_TITLE, PIPELINE_ID, PIPELINE_USER, PIPELINE_VERSION, PIPELINE_LABELS, PIPELINE_PARAMETERS, PIPELINE_DESCRIPTION, TIME_STAMP, PIPELINE_START_TIME, SDC_ID, PERMALINK, STAGE_NAME};
   }
}
