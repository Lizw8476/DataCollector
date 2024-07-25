package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.List;

public class OAuthConfigBean {
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Consumer Key",
      description = "OAuth Consumer Key",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "authType^",
      triggeredByValue = {"OAUTH"}
   )
   public CredentialValue consumerKey = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Consumer Secret",
      description = "OAuth Consumer Secret",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "authType^",
      triggeredByValue = {"OAUTH"}
   )
   public CredentialValue consumerSecret = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Token",
      description = "OAuth Consumer Token",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "authType^",
      triggeredByValue = {"OAUTH"}
   )
   public CredentialValue token = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Token Secret",
      description = "OAuth Token Secret",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "authType^",
      triggeredByValue = {"OAUTH"}
   )
   public CredentialValue tokenSecret = () -> {
      return "";
   };

   public String resolveConsumerKey(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.consumerKey, "consumerKey", context, groupName, prefix, issues);
   }

   public String resolveConsumerSecret(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.consumerSecret, "consumerSecret", context, groupName, prefix, issues);
   }

   public String resolveToken(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.token, "token", context, groupName, prefix, issues);
   }

   public String resolveTokenSecret(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.tokenSecret, "tokenSecret", context, groupName, prefix, issues);
   }

   private String resolveCredential(CredentialValue credentialValue, String property, Stage.Context context, String groupName, String prefix, List issues) {
      if (credentialValue == null) {
         return null;
      } else {
         try {
            return credentialValue.get();
         } catch (StageException var8) {
            issues.add(context.createConfigIssue(groupName, prefix + property, Errors.HTTP_29, new Object[]{property, var8.toString()}));
            return null;
         }
      }
   }
}
