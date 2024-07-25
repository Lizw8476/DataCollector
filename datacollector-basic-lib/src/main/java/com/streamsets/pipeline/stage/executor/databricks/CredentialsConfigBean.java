package com.streamsets.pipeline.stage.executor.databricks;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.List;

public class CredentialsConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Credential Type",
      displayPosition = 10,
      group = "#0"
   )
   @ValueChooserModel(CredentialTypeChooserValues.class)
   public CredentialType credentialType;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 20,
      group = "#0",
      dependsOn = "credentialType",
      triggeredByValue = {"PASSWORD"}
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 30,
      group = "#0",
      dependsOn = "credentialType",
      triggeredByValue = {"PASSWORD"}
   )
   public CredentialValue password = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Token",
      displayPosition = 30,
      group = "#0",
      dependsOn = "credentialType",
      triggeredByValue = {"TOKEN"}
   )
   public CredentialValue token = () -> {
      return "";
   };

   public String resolveUsername(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.username, "username", context, groupName, prefix, issues);
   }

   public String resolvePassword(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.password, "password", context, groupName, prefix, issues);
   }

   public String resolveToken(Stage.Context context, String groupName, String prefix, List issues) {
      return this.resolveCredential(this.token, "token", context, groupName, prefix, issues);
   }

   private String resolveCredential(CredentialValue credentialValue, String property, Stage.Context context, String groupName, String prefix, List issues) {
      if (credentialValue == null) {
         return null;
      } else {
         try {
            return credentialValue.get();
         } catch (StageException var8) {
            issues.add(context.createConfigIssue(groupName, prefix + property, com.streamsets.pipeline.lib.http.Errors.HTTP_29, new Object[]{property, var8.toString()}));
            return null;
         }
      }
   }
}
