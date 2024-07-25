package com.streamsets.pipeline.stage.origin.omniture;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.List;

public class HttpProxyConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Proxy URI",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useProxy^",
      triggeredByValue = {"true"}
   )
   public String proxyUri = "";
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useProxy^",
      triggeredByValue = {"true"}
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useProxy^",
      triggeredByValue = {"true"}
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
            issues.add(context.createConfigIssue(groupName, prefix + property, Errors.OMNITURE_04, new Object[]{property, var8.toString()}));
            return null;
         }
      }
   }
}
