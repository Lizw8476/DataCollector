package com.streamsets.pipeline.stage.destination.waveanalytics;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class LastModifiedBy {
   public String _type;
   public String name;
   public String _uid;
   public String profilePhotoUrl;
   private Map additionalProperties = new HashMap();

   public Map getAdditionalProperties() {
      return this.additionalProperties;
   }

   public void setAdditionalProperty(String name, Object value) {
      this.additionalProperties.put(name, value);
   }
}
