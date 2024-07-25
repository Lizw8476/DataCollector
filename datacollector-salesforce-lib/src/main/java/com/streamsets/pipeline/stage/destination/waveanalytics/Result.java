package com.streamsets.pipeline.stage.destination.waveanalytics;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class Result {
   public Boolean isDeletable;
   public String WorkflowType;
   public String _type;
   public String name;
   public LastModifiedBy _lastModifiedBy;
   public Integer RefreshFrequencySec;
   public String MasterLabel;
   public String _url;
   public String _uid;
   public String WorkflowStatus;
   public String nextRun;
   private Map additionalProperties = new HashMap();

   public Map getAdditionalProperties() {
      return this.additionalProperties;
   }

   public void setAdditionalProperty(String name, Object value) {
      this.additionalProperties.put(name, value);
   }
}
