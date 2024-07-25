package com.streamsets.pipeline.stage.destination.waveanalytics;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DataflowList {
   public List result = new ArrayList();
   private Map additionalProperties = new HashMap();

   public Map getAdditionalProperties() {
      return this.additionalProperties;
   }

   public void setAdditionalProperty(String name, Object value) {
      this.additionalProperties.put(name, value);
   }
}
