package com.streamsets.datacollector.config;

public abstract class RuleDefinition {
   private final String family;
   private final String id;
   private final String alertText;
   private final String condition;
   private final boolean sendEmail;
   private final boolean enabled;
   private boolean valid = true;
   private final long timestamp;

   public RuleDefinition(String family, String id, String condition, String alertText, boolean sendEmail, boolean enabled, long timestamp) {
      this.family = family;
      this.id = id;
      this.alertText = alertText;
      this.condition = condition;
      this.sendEmail = sendEmail;
      this.enabled = enabled;
      this.timestamp = timestamp;
   }

   public String getFamily() {
      return this.family;
   }

   public String getId() {
      return this.id;
   }

   public String getAlertText() {
      return this.alertText;
   }

   public String getCondition() {
      return this.condition;
   }

   public boolean isSendEmail() {
      return this.sendEmail;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public boolean isValid() {
      return this.valid;
   }

   public void setValid(boolean valid) {
      this.valid = valid;
   }

   public long getTimestamp() {
      return this.timestamp;
   }
}
