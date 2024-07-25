package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class RuleDefinition {
   private String id = null;
   private String condition = null;
   private String alertText = null;
   private Boolean sendEmail = null;
   private Boolean enabled = null;
   private Boolean valid = null;

   @ApiModelProperty("")
   @JsonProperty("id")
   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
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
   @JsonProperty("alertText")
   public String getAlertText() {
      return this.alertText;
   }

   public void setAlertText(String alertText) {
      this.alertText = alertText;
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

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class RuleDefinition {\n");
      sb.append("    id: ").append(StringUtil.toIndentedString(this.id)).append("\n");
      sb.append("    condition: ").append(StringUtil.toIndentedString(this.condition)).append("\n");
      sb.append("    alertText: ").append(StringUtil.toIndentedString(this.alertText)).append("\n");
      sb.append("    sendEmail: ").append(StringUtil.toIndentedString(this.sendEmail)).append("\n");
      sb.append("    enabled: ").append(StringUtil.toIndentedString(this.enabled)).append("\n");
      sb.append("    valid: ").append(StringUtil.toIndentedString(this.valid)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
