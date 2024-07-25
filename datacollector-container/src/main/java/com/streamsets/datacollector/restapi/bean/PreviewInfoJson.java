package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.streamsets.datacollector.execution.PreviewStatus;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PreviewInfoJson {
   private String previewerId;
   private PreviewStatus status;
   private String pipelineId;
   private Map<String, Object> attributes;

   public PreviewInfoJson() {
   }

   public PreviewInfoJson(String previewerId, PreviewStatus status, String pipelineId, Map<String, Object> attributes) {
      this.previewerId = previewerId;
      this.status = status;
      this.pipelineId = pipelineId;
      this.attributes = attributes;
   }

   public String getPreviewerId() {
      return this.previewerId;
   }

   public void setPreviewerId(String previewerId) {
      this.previewerId = previewerId;
   }

   public PreviewStatus getStatus() {
      return this.status;
   }

   public void setStatus(PreviewStatus previewStatus) {
      this.status = previewStatus;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public void setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
   }

   public Map<String, Object> getAttributes() {
      return this.attributes;
   }

   public void setAttributes(Map<String, Object> attributes) {
      this.attributes = attributes;
   }
}
