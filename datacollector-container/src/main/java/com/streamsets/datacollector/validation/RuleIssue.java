package com.streamsets.datacollector.validation;

import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.LocalizableString;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashMap;
import java.util.Map;

public class RuleIssue {
   private final String ruleId;
   private final LocalizableString message;
   private Map<String, Object> additionalInfo;

   public static RuleIssue createRuleIssue(String ruleId, ValidationError error, Object... args) {
      return new RuleIssue(ruleId, error, args);
   }

   private RuleIssue(String ruleId, ValidationError error, Object... args) {
      this.ruleId = ruleId;
      this.message = new ErrorMessage(error, args);
   }

   public void setAdditionalInfo(String key, Object value) {
      if (this.additionalInfo == null) {
         this.additionalInfo = new HashMap<String, Object>();
      }

      this.additionalInfo.put(key, value);
   }

   public Map<String, Object> getAdditionalInfo() {
      return this.additionalInfo;
   }

   public String getRuleId() {
      return this.ruleId;
   }

   public String getMessage() {
      return this.message.getLocalized();
   }

   public String toString() {
      return Utils.format("Rule[id='{}' message='{}']", new Object[]{this.ruleId, this.message});
   }
}
