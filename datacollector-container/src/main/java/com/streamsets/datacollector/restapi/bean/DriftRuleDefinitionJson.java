package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.DriftRuleDefinition;
import com.streamsets.pipeline.api.impl.Utils;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DriftRuleDefinitionJson {
   private final DriftRuleDefinition driftRuleDefinition;

   @JsonCreator
   public DriftRuleDefinitionJson(@JsonProperty("id") String id, @JsonProperty("label") String label, @JsonProperty("lane") String lane, @JsonProperty("samplingPercentage") double samplingPercentage, @JsonProperty("samplingRecordsToRetain") int samplingRecordsToRetain, @JsonProperty("condition") String condition, @JsonProperty("alertEnabled") boolean alertEnabled, @JsonProperty("alertText") String alertText, @JsonProperty("meterEnabled") boolean meterEnabled, @JsonProperty("sendEmail") boolean sendEmail, @JsonProperty("enabled") boolean enabled, @JsonProperty("timestamp") long timestamp) {
      this.driftRuleDefinition = new DriftRuleDefinition(id, label, lane, samplingPercentage, samplingRecordsToRetain, condition, alertEnabled, alertText, meterEnabled, sendEmail, enabled, timestamp);
   }

   public DriftRuleDefinitionJson(DriftRuleDefinition driftRuleDefinition) {
      Utils.checkNotNull(driftRuleDefinition, "driftRuleDefinition");
      this.driftRuleDefinition = driftRuleDefinition;
   }

   public String getId() {
      return this.driftRuleDefinition.getId();
   }

   public String getAlertText() {
      return this.driftRuleDefinition.getAlertText();
   }

   public String getCondition() {
      return this.driftRuleDefinition.getCondition();
   }

   public boolean isSendEmail() {
      return this.driftRuleDefinition.isSendEmail();
   }

   public boolean isEnabled() {
      return this.driftRuleDefinition.isEnabled();
   }

   public boolean isValid() {
      return this.driftRuleDefinition.isValid();
   }

   public String getLabel() {
      return this.driftRuleDefinition.getLabel();
   }

   public String getLane() {
      return this.driftRuleDefinition.getLane();
   }

   public double getSamplingPercentage() {
      return this.driftRuleDefinition.getSamplingPercentage();
   }

   public int getSamplingRecordsToRetain() {
      return this.driftRuleDefinition.getSamplingRecordsToRetain();
   }

   public boolean isAlertEnabled() {
      return this.driftRuleDefinition.isAlertEnabled();
   }

   public boolean isMeterEnabled() {
      return this.driftRuleDefinition.isMeterEnabled();
   }

   public long getTimestamp() {
      return this.driftRuleDefinition.getTimestamp();
   }

   @JsonIgnore
   public DriftRuleDefinition getDriftRuleDefinition() {
      return this.driftRuleDefinition;
   }
}
