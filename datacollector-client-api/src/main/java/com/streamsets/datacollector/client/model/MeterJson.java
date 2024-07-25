package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class MeterJson {
   private Long count = null;
   private Long m1Rate = null;
   private Long m5Rate = null;
   private Long m15Rate = null;
   private Long m30Rate = null;
   private Long h1Rate = null;
   private Long h6Rate = null;
   private Long h12Rate = null;
   private Long h24Rate = null;
   private Long meanRate = null;
   private String units = null;

   @ApiModelProperty("")
   @JsonProperty("count")
   public Long getCount() {
      return this.count;
   }

   public void setCount(Long count) {
      this.count = count;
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
   @JsonProperty("m15_rate")
   public Long getM15Rate() {
      return this.m15Rate;
   }

   public void setM15Rate(Long m15Rate) {
      this.m15Rate = m15Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("m30_rate")
   public Long getM30Rate() {
      return this.m30Rate;
   }

   public void setM30Rate(Long m30Rate) {
      this.m30Rate = m30Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("h1_rate")
   public Long getH1Rate() {
      return this.h1Rate;
   }

   public void setH1Rate(Long h1Rate) {
      this.h1Rate = h1Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("h6_rate")
   public Long getH6Rate() {
      return this.h6Rate;
   }

   public void setH6Rate(Long h6Rate) {
      this.h6Rate = h6Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("h12_rate")
   public Long getH12Rate() {
      return this.h12Rate;
   }

   public void setH12Rate(Long h12Rate) {
      this.h12Rate = h12Rate;
   }

   @ApiModelProperty("")
   @JsonProperty("h24_rate")
   public Long getH24Rate() {
      return this.h24Rate;
   }

   public void setH24Rate(Long h24Rate) {
      this.h24Rate = h24Rate;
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
   @JsonProperty("units")
   public String getUnits() {
      return this.units;
   }

   public void setUnits(String units) {
      this.units = units;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class MeterJson {\n");
      sb.append("    count: ").append(StringUtil.toIndentedString(this.count)).append("\n");
      sb.append("    m1Rate: ").append(StringUtil.toIndentedString(this.m1Rate)).append("\n");
      sb.append("    m5Rate: ").append(StringUtil.toIndentedString(this.m5Rate)).append("\n");
      sb.append("    m15Rate: ").append(StringUtil.toIndentedString(this.m15Rate)).append("\n");
      sb.append("    m30Rate: ").append(StringUtil.toIndentedString(this.m30Rate)).append("\n");
      sb.append("    h1Rate: ").append(StringUtil.toIndentedString(this.h1Rate)).append("\n");
      sb.append("    h6Rate: ").append(StringUtil.toIndentedString(this.h6Rate)).append("\n");
      sb.append("    h12Rate: ").append(StringUtil.toIndentedString(this.h12Rate)).append("\n");
      sb.append("    h24Rate: ").append(StringUtil.toIndentedString(this.h24Rate)).append("\n");
      sb.append("    meanRate: ").append(StringUtil.toIndentedString(this.meanRate)).append("\n");
      sb.append("    units: ").append(StringUtil.toIndentedString(this.units)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
