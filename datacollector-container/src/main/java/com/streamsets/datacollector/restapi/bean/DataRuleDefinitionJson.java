package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.pipeline.api.impl.Utils;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class DataRuleDefinitionJson {
   private final DataRuleDefinition dataRuleDefinition;

   @JsonCreator
   public DataRuleDefinitionJson(@JsonProperty("id") String id, @JsonProperty("label") String label, @JsonProperty("lane") String lane, @JsonProperty("samplingPercentage") double samplingPercentage, @JsonProperty("samplingRecordsToRetain") int samplingRecordsToRetain, @JsonProperty("condition") String condition, @JsonProperty("alertEnabled") boolean alertEnabled, @JsonProperty("alertText") String alertText, @JsonProperty("thresholdType") ThresholdTypeJson thresholdTypeJson, @JsonProperty("thresholdValue") String thresholdValue, @JsonProperty("minVolume") long minVolume, @JsonProperty("meterEnabled") boolean meterEnabled, @JsonProperty("sendEmail") boolean sendEmail, @JsonProperty("enabled") boolean enabled, @JsonProperty("timestamp") long timestamp) {
      this.dataRuleDefinition = new DataRuleDefinition(id, label, lane, samplingPercentage, samplingRecordsToRetain, condition, alertEnabled, alertText, BeanHelper.unwrapThresholdType(thresholdTypeJson), thresholdValue, minVolume, meterEnabled, sendEmail, enabled, timestamp);
   }

   public DataRuleDefinitionJson(DataRuleDefinition dataRuleDefinition) {
      Utils.checkNotNull(dataRuleDefinition, "dataRuleDefinition");
      this.dataRuleDefinition = dataRuleDefinition;
   }

   public String getId() {
      return this.dataRuleDefinition.getId();
   }

   public String getAlertText() {
      return this.dataRuleDefinition.getAlertText();
   }

   public String getCondition() {
      return this.dataRuleDefinition.getCondition();
   }

   public boolean isSendEmail() {
      return this.dataRuleDefinition.isSendEmail();
   }

   public boolean isEnabled() {
      return this.dataRuleDefinition.isEnabled();
   }

   public boolean isValid() {
      return this.dataRuleDefinition.isValid();
   }

   public String getLabel() {
      return this.dataRuleDefinition.getLabel();
   }

   public String getLane() {
      return this.dataRuleDefinition.getLane();
   }

   public double getSamplingPercentage() {
      return this.dataRuleDefinition.getSamplingPercentage();
   }

   public int getSamplingRecordsToRetain() {
      return this.dataRuleDefinition.getSamplingRecordsToRetain();
   }

   public boolean isAlertEnabled() {
      return this.dataRuleDefinition.isAlertEnabled();
   }

   public ThresholdTypeJson getThresholdType() {
      return BeanHelper.wrapThresholdType(this.dataRuleDefinition.getThresholdType());
   }

   public String getThresholdValue() {
      return this.dataRuleDefinition.getThresholdValue();
   }

   public long getMinVolume() {
      return this.dataRuleDefinition.getMinVolume();
   }

   public boolean isMeterEnabled() {
      return this.dataRuleDefinition.isMeterEnabled();
   }

   public long getTimestamp() {
      return this.dataRuleDefinition.getTimestamp();
   }

   @JsonIgnore
   public DataRuleDefinition getDataRuleDefinition() {
      return this.dataRuleDefinition;
   }
}
