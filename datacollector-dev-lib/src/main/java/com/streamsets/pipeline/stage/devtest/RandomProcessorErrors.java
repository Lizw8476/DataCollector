package com.streamsets.pipeline.stage.devtest;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum RandomProcessorErrors implements ErrorCode {
   RANDOM_01("This is a random error record", "The stage is configured to generate random Error Records", "Do nothing, the stage is properly configured. You can check the [Getting Started](https://docs.streamsets.com/portal/datacollector/latest/help/datacollector/UserGuide/Getting_Started/GettingStarted_Title.html#concept_htw_ghg_jq) or the [Development Stages](https://docs.streamsets.com/portal/datacollector/latest/help/datacollector/UserGuide/Pipeline_Design/DevStages.html?hl=random%2Crecor)guides if you want more information on how to create pipelines with StreamSets Data Collector."),
   RANDOM_02("Stage Error reported by RandomErrorProcessor", "The stage is configured to generate random Stage Errors", "Do nothing, the stage is properly configured. You can check the [Getting Started](https://docs.streamsets.com/portal/datacollector/latest/help/datacollector/UserGuide/Getting_Started/GettingStarted_Title.html#concept_htw_ghg_jq) guide to consult some informat ion on how to get started on using pipelines with StreamSets Data Collector");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private RandomProcessorErrors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
      this.humanReadableMessage = humanReadableMessage;
      this.technicalMessage = technicalMessage;
      this.remediationSteps = remediationSteps;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.humanReadableMessage;
   }

   public String getTechnicalMessage() {
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static RandomProcessorErrors[] $values() {
      return new RandomProcessorErrors[]{RANDOM_01, RANDOM_02};
   }
}
