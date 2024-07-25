package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.streamsets.datacollector.util.NullDeserializer;
import com.streamsets.datacollector.validation.RuleIssue;
import java.util.Map;

@JsonDeserialize(
   using = NullDeserializer.Object.class
)
public class RuleIssueJson {
   private final RuleIssue ruleIssue;

   public RuleIssueJson(RuleIssue ruleIssue) {
      this.ruleIssue = ruleIssue;
   }

   public Map<String, Object> getAdditionalInfo() {
      return this.ruleIssue.getAdditionalInfo();
   }

   public String getMessage() {
      return this.ruleIssue.getMessage();
   }

   public String getRuleId() {
      return this.ruleIssue.getRuleId();
   }

   @JsonIgnore
   public RuleIssue getRuleIssue() {
      return this.ruleIssue;
   }
}
