package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class MetricsRuleDefinitionJson {
   private String id = null;
   private String alertText = null;
   private String metricId = null;
   private MetricTypeEnum metricType = null;
   private MetricElementEnum metricElement = null;
   private String condition = null;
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
   @JsonProperty("alertText")
   public String getAlertText() {
      return this.alertText;
   }

   public void setAlertText(String alertText) {
      this.alertText = alertText;
   }

   @ApiModelProperty("")
   @JsonProperty("metricId")
   public String getMetricId() {
      return this.metricId;
   }

   public void setMetricId(String metricId) {
      this.metricId = metricId;
   }

   @ApiModelProperty("")
   @JsonProperty("metricType")
   public MetricTypeEnum getMetricType() {
      return this.metricType;
   }

   public void setMetricType(MetricTypeEnum metricType) {
      this.metricType = metricType;
   }

   @ApiModelProperty("")
   @JsonProperty("metricElement")
   public MetricElementEnum getMetricElement() {
      return this.metricElement;
   }

   public void setMetricElement(MetricElementEnum metricElement) {
      this.metricElement = metricElement;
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
      sb.append("class MetricsRuleDefinitionJson {\n");
      sb.append("    id: ").append(StringUtil.toIndentedString(this.id)).append("\n");
      sb.append("    alertText: ").append(StringUtil.toIndentedString(this.alertText)).append("\n");
      sb.append("    metricId: ").append(StringUtil.toIndentedString(this.metricId)).append("\n");
      sb.append("    metricType: ").append(StringUtil.toIndentedString(this.metricType)).append("\n");
      sb.append("    metricElement: ").append(StringUtil.toIndentedString(this.metricElement)).append("\n");
      sb.append("    condition: ").append(StringUtil.toIndentedString(this.condition)).append("\n");
      sb.append("    sendEmail: ").append(StringUtil.toIndentedString(this.sendEmail)).append("\n");
      sb.append("    enabled: ").append(StringUtil.toIndentedString(this.enabled)).append("\n");
      sb.append("    valid: ").append(StringUtil.toIndentedString(this.valid)).append("\n");
      sb.append("    timestamp: ").append(StringUtil.toIndentedString(this.timestamp)).append("\n");
      sb.append("}");
      return sb.toString();
   }

   public static enum MetricTypeEnum {
      GAUGE("GAUGE"),
      COUNTER("COUNTER"),
      HISTOGRAM("HISTOGRAM"),
      METER("METER"),
      TIMER("TIMER");

      private String value;

      private MetricTypeEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static MetricTypeEnum[] $values() {
         return new MetricTypeEnum[]{GAUGE, COUNTER, HISTOGRAM, METER, TIMER};
      }
   }

   public static enum MetricElementEnum {
      COUNTER_COUNT("COUNTER_COUNT"),
      HISTOGRAM_COUNT("HISTOGRAM_COUNT"),
      HISTOGRAM_MAX("HISTOGRAM_MAX"),
      HISTOGRAM_MIN("HISTOGRAM_MIN"),
      HISTOGRAM_MEAN("HISTOGRAM_MEAN"),
      HISTOGRAM_MEDIAN("HISTOGRAM_MEDIAN"),
      HISTOGRAM_P50("HISTOGRAM_P50"),
      HISTOGRAM_P75("HISTOGRAM_P75"),
      HISTOGRAM_P95("HISTOGRAM_P95"),
      HISTOGRAM_P98("HISTOGRAM_P98"),
      HISTOGRAM_P99("HISTOGRAM_P99"),
      HISTOGRAM_P999("HISTOGRAM_P999"),
      HISTOGRAM_STD_DEV("HISTOGRAM_STD_DEV"),
      METER_COUNT("METER_COUNT"),
      METER_M1_RATE("METER_M1_RATE"),
      METER_M5_RATE("METER_M5_RATE"),
      METER_M15_RATE("METER_M15_RATE"),
      METER_M30_RATE("METER_M30_RATE"),
      METER_H1_RATE("METER_H1_RATE"),
      METER_H6_RATE("METER_H6_RATE"),
      METER_H12_RATE("METER_H12_RATE"),
      METER_H24_RATE("METER_H24_RATE"),
      METER_MEAN_RATE("METER_MEAN_RATE"),
      TIMER_COUNT("TIMER_COUNT"),
      TIMER_MAX("TIMER_MAX"),
      TIMER_MIN("TIMER_MIN"),
      TIMER_MEAN("TIMER_MEAN"),
      TIMER_P50("TIMER_P50"),
      TIMER_P75("TIMER_P75"),
      TIMER_P95("TIMER_P95"),
      TIMER_P98("TIMER_P98"),
      TIMER_P99("TIMER_P99"),
      TIMER_P999("TIMER_P999"),
      TIMER_STD_DEV("TIMER_STD_DEV"),
      TIMER_M1_RATE("TIMER_M1_RATE"),
      TIMER_M5_RATE("TIMER_M5_RATE"),
      TIMER_M15_RATE("TIMER_M15_RATE"),
      TIMER_MEAN_RATE("TIMER_MEAN_RATE"),
      CURRENT_BATCH_AGE("CURRENT_BATCH_AGE"),
      TIME_IN_CURRENT_STAGE("TIME_IN_CURRENT_STAGE"),
      TIME_OF_LAST_RECEIVED_RECORD("TIME_OF_LAST_RECEIVED_RECORD"),
      LAST_BATCH_INPUT_RECORDS_COUNT("LAST_BATCH_INPUT_RECORDS_COUNT"),
      LAST_BATCH_OUTPUT_RECORDS_COUNT("LAST_BATCH_OUTPUT_RECORDS_COUNT"),
      LAST_BATCH_ERROR_RECORDS_COUNT("LAST_BATCH_ERROR_RECORDS_COUNT"),
      LAST_BATCH_ERROR_MESSAGES_COUNT("LAST_BATCH_ERROR_MESSAGES_COUNT");

      private String value;

      private MetricElementEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static MetricElementEnum[] $values() {
         return new MetricElementEnum[]{COUNTER_COUNT, HISTOGRAM_COUNT, HISTOGRAM_MAX, HISTOGRAM_MIN, HISTOGRAM_MEAN, HISTOGRAM_MEDIAN, HISTOGRAM_P50, HISTOGRAM_P75, HISTOGRAM_P95, HISTOGRAM_P98, HISTOGRAM_P99, HISTOGRAM_P999, HISTOGRAM_STD_DEV, METER_COUNT, METER_M1_RATE, METER_M5_RATE, METER_M15_RATE, METER_M30_RATE, METER_H1_RATE, METER_H6_RATE, METER_H12_RATE, METER_H24_RATE, METER_MEAN_RATE, TIMER_COUNT, TIMER_MAX, TIMER_MIN, TIMER_MEAN, TIMER_P50, TIMER_P75, TIMER_P95, TIMER_P98, TIMER_P99, TIMER_P999, TIMER_STD_DEV, TIMER_M1_RATE, TIMER_M5_RATE, TIMER_M15_RATE, TIMER_MEAN_RATE, CURRENT_BATCH_AGE, TIME_IN_CURRENT_STAGE, TIME_OF_LAST_RECEIVED_RECORD, LAST_BATCH_INPUT_RECORDS_COUNT, LAST_BATCH_OUTPUT_RECORDS_COUNT, LAST_BATCH_ERROR_RECORDS_COUNT, LAST_BATCH_ERROR_MESSAGES_COUNT};
      }
   }
}
