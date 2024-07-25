package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.HashMap;
import java.util.Map;

public abstract class WebhookCommonConfig {
   private static final String DEFAULT_CONTENT_TYPE = "application/json";
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Webhook URL",
      description = "The Webhook HTTP resource URL",
      displayPosition = 200
   )
   public String webhookUrl = "";
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Headers",
      defaultValue = "{}",
      description = "Headers to include in the request",
      displayPosition = 210,
      group = "NOTIFICATIONS"
   )
   public Map headers = new HashMap();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "HTTP Method",
      defaultValue = "POST",
      description = "HTTP method to send",
      displayPosition = 220,
      group = "NOTIFICATIONS"
   )
   @ValueChooserModel(HttpMethodChooserValues.class)
   public HttpMethod httpMethod;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Content Type",
      defaultValue = "application/json",
      description = "Content-Type header to be sent with the request; used if that header is not already present",
      displayPosition = 250,
      dependsOn = "httpMethod",
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"POST", "PUT", "DELETE"},
      group = "NOTIFICATIONS"
   )
   public String contentType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Authentication Type",
      defaultValue = "NONE",
      displayPosition = 260,
      group = "NOTIFICATIONS"
   )
   @ValueChooserModel(AuthenticationTypeChooserValues.class)
   public AuthenticationType authType;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 270,
      group = "NOTIFICATIONS",
      dependsOn = "authType",
      triggeredByValue = {"BASIC", "DIGEST", "UNIVERSAL"}
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 280,
      group = "NOTIFICATIONS",
      dependsOn = "authType",
      triggeredByValue = {"BASIC", "DIGEST", "UNIVERSAL"}
   )
   public CredentialValue password;

   public WebhookCommonConfig() {
      this.httpMethod = HttpMethod.POST;
      this.contentType = "application/json";
      this.authType = AuthenticationType.NONE;
   }
}
