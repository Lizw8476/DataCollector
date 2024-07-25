package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class DataRuleDefinitionJson {
   private String id = null;
   private String label = null;
   private String lane = null;
   private Double samplingPercentage = null;
   private Integer samplingRecordsToRetain = null;
   private String condition = null;
   private Boolean alertEnabled = null;
   private String alertText = null;
   private ThresholdTypeEnum thresholdType = null;
   private String thresholdValue = null;
   private Long minVolume = null;
   private Boolean meterEnabled = null;
   private Boolean sendEmail = null;
   private Boolean enabled = null;
   private Boolean valid = null;
   private long timestamp;

   @ApiModelProperty("")
   @JsonProperty("id")
   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   @ApiModelProperty("")
   @JsonProperty("label")
   public String getLabel() {
      return this.label;
   }

   public void setLabel(String label) {
      this.label = label;
   }

   @ApiModelProperty("")
   @JsonProperty("lane")
   public String getLane() {
      return this.lane;
   }

   public void setLane(String lane) {
      this.lane = lane;
   }

   @ApiModelProperty("")
   @JsonProperty("samplingPercentage")
   public Double getSamplingPercentage() {
      return this.samplingPercentage;
   }

   public void setSamplingPercentage(Double samplingPercentage) {
      this.samplingPercentage = samplingPercentage;
   }

   @ApiModelProperty("")
   @JsonProperty("samplingRecordsToRetain")
   public Integer getSamplingRecordsToRetain() {
      return this.samplingRecordsToRetain;
   }

   public void setSamplingRecordsToRetain(Integer samplingRecordsToRetain) {
      this.samplingRecordsToRetain = samplingRecordsToRetain;
   }

   @ApiModelProperty("")
   @JsonProperty("condition")
   public String getCondition() {
      return this.condition;
   }

   public void setCondition(String condition) {
      this.condition = condition;
   }

   @ApiModelProperty("")
   @JsonProperty("alertEnabled")
   public Boolean getAlertEnabled() {
      return this.alertEnabled;
   }

   public void setAlertEnabled(Boolean alertEnabled) {
      this.alertEnabled = alertEnabled;
   }

   @ApiModelProperty("")
   @JsonProperty("alertText")
   public String getAlertText() {
      return this.alertText;
   }

   public void setAlertText(String alertText) {
      this.alertText = alertText;
   }

   @ApiModelProperty("")
   @JsonProperty("thresholdType")
   public ThresholdTypeEnum getThresholdType() {
      return this.thresholdType;
   }

   public void setThresholdType(ThresholdTypeEnum thresholdType) {
      this.thresholdType = thresholdType;
   }

   @ApiModelProperty("")
   @JsonProperty("thresholdValue")
   public String getThresholdValue() {
      return this.thresholdValue;
   }

   public void setThresholdValue(String thresholdValue) {
      this.thresholdValue = thresholdValue;
   }

   @ApiModelProperty("")
   @JsonProperty("minVolume")
   public Long getMinVolume() {
      return this.minVolume;
   }

   public void setMinVolume(Long minVolume) {
      this.minVolume = minVolume;
   }

   @ApiModelProperty("")
   @JsonProperty("meterEnabled")
   public Boolean getMeterEnabled() {
      return this.meterEnabled;
   }

   public void setMeterEnabled(Boolean meterEnabled) {
      this.meterEnabled = meterEnabled;
   }

   @ApiModelProperty("")
   @JsonProperty("sendEmail")
   public Boolean getSendEmail() {
      return this.sendEmail;
   }

   public void setSendEmail(Boolean sendEmail) {
      this.sendEmail = sendEmail;
   }

   @ApiModelProperty("")
   @JsonProperty("enabled")
   public Boolean getEnabled() {
      return this.enabled;
   }

   public void setEnabled(Boolean enabled) {
      this.enabled = enabled;
   }

   @ApiModelProperty("")
   @JsonProperty("valid")
   public Boolean getValid() {
      return this.valid;
   }

   public void setValid(Boolean valid) {
      this.valid = valid;
   }

   @ApiModelProperty("")
   @JsonProperty("timestamp")
   public long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(long timestamp) {
      this.timestamp = timestamp;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class DataRuleDefinitionJson {\n");
      sb.append("    id: ").append(StringUtil.toIndentedString(this.id)).append("\n");
      sb.append("    label: ").append(StringUtil.toIndentedString(this.label)).append("\n");
      sb.append("    lane: ").append(StringUtil.toIndentedString(this.lane)).append("\n");
      sb.append("    samplingPercentage: ").append(StringUtil.toIndentedString(this.samplingPercentage)).append("\n");
      sb.append("    samplingRecordsToRetain: ").append(StringUtil.toIndentedString(this.samplingRecordsToRetain)).append("\n");
      sb.append("    condition: ").append(StringUtil.toIndentedString(this.condition)).append("\n");
      sb.append("    alertEnabled: ").append(StringUtil.toIndentedString(this.alertEnabled)).append("\n");
      sb.append("    alertText: ").append(StringUtil.toIndentedString(this.alertText)).append("\n");
      sb.append("    thresholdType: ").append(StringUtil.toIndentedString(this.thresholdType)).append("\n");
      sb.append("    thresholdValue: ").append(StringUtil.toIndentedString(this.thresholdValue)).append("\n");
      sb.append("    minVolume: ").append(StringUtil.toIndentedString(this.minVolume)).append("\n");
      sb.append("    meterEnabled: ").append(StringUtil.toIndentedString(this.meterEnabled)).append("\n");
      sb.append("    sendEmail: ").append(StringUtil.toIndentedString(this.sendEmail)).append("\n");
      sb.append("    enabled: ").append(StringUtil.toIndentedString(this.enabled)).append("\n");
      sb.append("    valid: ").append(StringUtil.toIndentedString(this.valid)).append("\n");
      sb.append("    timestamp: ").append(StringUtil.toIndentedString(this.timestamp)).append("\n");
      sb.append("}");
      return sb.toString();
   }

   public static enum ThresholdTypeEnum {
      COUNT("COUNT"),
      PERCENTAGE("PERCENTAGE");

      private String value;

      private ThresholdTypeEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static ThresholdTypeEnum[] $values() {
         return new ThresholdTypeEnum[]{COUNT, PERCENTAGE};
      }
   }
}
