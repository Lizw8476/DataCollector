package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.HashMap;
import java.util.Map;

@ApiModel(
   description = ""
)
public class RuleIssueJson {
   private String message = null;
   private Map<String, Object> additionalInfo = new HashMap<String, Object>();
   private String ruleId = null;

   @ApiModelProperty("")
   @JsonProperty("message")
   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   @ApiModelProperty("")
   @JsonProperty("additionalInfo")
   public Map<String, Object> getAdditionalInfo() {
      return this.additionalInfo;
   }

   public void setAdditionalInfo(Map<String, Object> additionalInfo) {
      this.additionalInfo = additionalInfo;
   }

   @ApiModelProperty("")
   @JsonProperty("ruleId")
   public String getRuleId() {
      return this.ruleId;
   }

   public void setRuleId(String ruleId) {
      this.ruleId = ruleId;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class RuleIssueJson {\n");
      sb.append("    message: ").append(StringUtil.toIndentedString(this.message)).append("\n");
      sb.append("    additionalInfo: ").append(StringUtil.toIndentedString(this.additionalInfo)).append("\n");
      sb.append("    ruleId: ").append(StringUtil.toIndentedString(this.ruleId)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
