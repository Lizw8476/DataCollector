package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class TimerJson {
   private Long count = null;
   private Long max = null;
   private Long mean = null;
   private Long min = null;
   private Long p50 = null;
   private Long p75 = null;
   private Long p95 = null;
   private Long p98 = null;
   private Long p99 = null;
   private Long p999 = null;
   private Long stddev = null;
   private Long m15Rate = null;
   private Long m1Rate = null;
   private Long m5Rate = null;
   private Long meanRate = null;
   private String durationUnits = null;
   private String rateUnits = null;

   @ApiModelProperty("")
   @JsonProperty("count")
   public Long getCount() {
      return this.count;
   }

   public void setCount(Long count) {
      this.count = count;
   }

   @ApiModelProperty("")
   @JsonProperty("max")
   public Long getMax() {
      return this.max;
   }

   public void setMax(Long max) {
      this.max = max;
   }

   @ApiModelProperty("")
   @JsonProperty("mean")
   public Long getMean() {
      return this.mean;
   }

   public void setMean(Long mean) {
      this.mean = mean;
   }

   @ApiModelProperty("")
   @JsonProperty("min")
   public Long getMin() {
      return this.min;
   }

   public void setMin(Long min) {
      this.min = min;
   }

   @ApiModelProperty("")
   @JsonProperty("p50")
   public Long getP50() {
      return this.p50;
   }

   public void setP50(Long p50) {
      this.p50 = p50;
   }

   @ApiModelProperty("")
   @JsonProperty("p75")
   public Long getP75() {
      return this.p75;
   }

   public void setP75(Long p75) {
      this.p75 = p75;
   }

   @ApiModelProperty("")
   @JsonProperty("p95")
   public Long getP95() {
      return this.p95;
   }

   public void setP95(Long p95) {
      this.p95 = p95;
   }

   @ApiModelProperty("")
   @JsonProperty("p98")
   public Long getP98() {
      return this.p98;
   }

   public void setP98(Long p98) {
      this.p98 = p98;
   }

   @ApiModelProperty("")
   @JsonProperty("p99")
   public Long getP99() {
      return this.p99;
   }

   public void setP99(Long p99) {
      this.p99 = p99;
   }

   @ApiModelProperty("")
   @JsonProperty("p999")
   public Long getP999() {
      return this.p999;
   }

   public void setP999(Long p999) {
      this.p999 = p999;
   }

   @ApiModelProperty("")
   @JsonProperty("stddev")
   public Long getStddev() {
      return this.stddev;
   }

   public void setStddev(Long stddev) {
      this.stddev = stddev;
   }

   @ApiModelProperty("")
   @JsonProperty("m15_rate")
   public Long getM15Rate() {
      return this.m15Rate;
   }

   public void setM15Rate(Long m15Rate) {
      this.m15Rate = m15Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("m1_rate")
   public Long getM1Rate() {
      return this.m1Rate;
   }

   public void setM1Rate(Long m1Rate) {
      this.m1Rate = m1Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("m5_rate")
   public Long getM5Rate() {
      return this.m5Rate;
   }

   public void setM5Rate(Long m5Rate) {
      this.m5Rate = m5Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("mean_rate")
   public Long getMeanRate() {
      return this.meanRate;
   }

   public void setMeanRate(Long meanRate) {
      this.meanRate = meanRate;
   }

   @ApiModelProperty("")
   @JsonProperty("duration_units")
   public String getDurationUnits() {
      return this.durationUnits;
   }

   public void setDurationUnits(String durationUnits) {
      this.durationUnits = durationUnits;
   }

   @ApiModelProperty("")
   @JsonProperty("rate_units")
   public String getRateUnits() {
      return this.rateUnits;
   }

   public void setRateUnits(String rateUnits) {
      this.rateUnits = rateUnits;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class TimerJson {\n");
      sb.append("    count: ").append(StringUtil.toIndentedString(this.count)).append("\n");
      sb.append("    max: ").append(StringUtil.toIndentedString(this.max)).append("\n");
      sb.append("    mean: ").append(StringUtil.toIndentedString(this.mean)).append("\n");
      sb.append("    min: ").append(StringUtil.toIndentedString(this.min)).append("\n");
      sb.append("    p50: ").append(StringUtil.toIndentedString(this.p50)).append("\n");
      sb.append("    p75: ").append(StringUtil.toIndentedString(this.p75)).append("\n");
      sb.append("    p95: ").append(StringUtil.toIndentedString(this.p95)).append("\n");
      sb.append("    p98: ").append(StringUtil.toIndentedString(this.p98)).append("\n");
      sb.append("    p99: ").append(StringUtil.toIndentedString(this.p99)).append("\n");
      sb.append("    p999: ").append(StringUtil.toIndentedString(this.p999)).append("\n");
      sb.append("    stddev: ").append(StringUtil.toIndentedString(this.stddev)).append("\n");
      sb.append("    m15Rate: ").append(StringUtil.toIndentedString(this.m15Rate)).append("\n");
      sb.append("    m1Rate: ").append(StringUtil.toIndentedString(this.m1Rate)).append("\n");
      sb.append("    m5Rate: ").append(StringUtil.toIndentedString(this.m5Rate)).append("\n");
      sb.append("    meanRate: ").append(StringUtil.toIndentedString(this.meanRate)).append("\n");
      sb.append("    durationUnits: ").append(StringUtil.toIndentedString(this.durationUnits)).append("\n");
      sb.append("    rateUnits: ").append(StringUtil.toIndentedString(this.rateUnits)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
