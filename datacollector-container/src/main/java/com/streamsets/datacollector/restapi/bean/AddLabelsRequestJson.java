package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class AddLabelsRequestJson {
   private final List<String> labels;
   private final List<String> pipelineNames;

   @JsonCreator
   public AddLabelsRequestJson(@JsonProperty("labels") List<String> labels, @JsonProperty("pipelineNames") List<String> pipelineNames) {
      this.labels = labels;
      this.pipelineNames = pipelineNames;
   }

   public final List<String> getLabels() {
      return this.labels;
   }

   public final List<String> getPipelineNames() {
      return this.pipelineNames;
   }
}
