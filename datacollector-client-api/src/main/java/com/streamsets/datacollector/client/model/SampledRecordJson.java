package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class SampledRecordJson {
   private RecordJson record = null;
   private Boolean matchedCondition = null;

   @ApiModelProperty("")
   @JsonProperty("record")
   public RecordJson getRecord() {
      return this.record;
   }

   public void setRecord(RecordJson record) {
      this.record = record;
   }

   @ApiModelProperty("")
   @JsonProperty("matchedCondition")
   public Boolean getMatchedCondition() {
      return this.matchedCondition;
   }

   public void setMatchedCondition(Boolean matchedCondition) {
      this.matchedCondition = matchedCondition;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class SampledRecordJson {\n");
      sb.append("    record: ").append(StringUtil.toIndentedString(this.record)).append("\n");
      sb.append("    matchedCondition: ").append(StringUtil.toIndentedString(this.matchedCondition)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
