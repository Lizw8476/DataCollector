package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.List;

public class PasswordAuthConfigBean {
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 10,
      group = "#0",
      dependsOn = "authType^",
      triggeredByValue = {"BASIC", "DIGEST", "UNIVERSAL"}
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 20,
      group = "#0",
      dependsOn = "authType^",
      triggeredByValue = {"BASIC", "DIGEST", "UNIVERSAL"}
   )
   public CredentialValue password = () -> {
      return "";
   };

   public String resolveUsername(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.username, "username", context, groupName, prefix, issues);
   }

   public String resolvePassword(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.password, "password", context, groupName, prefix, issues);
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
