package com.streamsets.datacollector.event.dto;

import java.util.List;

public class UpdateRuntimeInfoEvent implements Event {
   private String pipelineId;
   private List attributes;

   public String getPipelineId() {
      return this.pipelineId;
   }

   public void setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
   }

   public List getAttributes() {
      return this.attributes;
   }

   public void setAttributes(List attributes) {
      this.attributes = attributes;
   }
}
