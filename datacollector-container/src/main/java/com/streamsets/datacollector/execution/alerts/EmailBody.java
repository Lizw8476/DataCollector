package com.streamsets.datacollector.execution.alerts;

public class EmailBody {
   private static final String EMAIL_BODY_PARAM_INITIAL_CHAR = "${";
   private static final String EMAIL_BODY_PARAM_FINAL_CHAR = "}";
   private String emailBody;

   public EmailBody(String emailBody) {
      this.emailBody = emailBody;
   }

   public String getEmailBody() {
      return this.emailBody;
   }

   public void define(String paramName, String value) {
      this.emailBody = this.emailBody.replace("${" + paramName + "}", value);
   }
}
