package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class HistogramJson {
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

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class HistogramJson {\n");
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
      sb.append("}");
      return sb.toString();
   }
}
