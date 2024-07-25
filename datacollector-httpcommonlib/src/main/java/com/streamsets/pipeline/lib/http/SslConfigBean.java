package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Paths;
import java.util.List;

/** @deprecated */
@Deprecated
public class SslConfigBean {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Path to Trust Store",
      displayPosition = 10,
      group = "#0"
   )
   public String trustStorePath = "";
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 20,
      group = "#0"
   )
   public CredentialValue trustStorePassword = () -> {
      return "";
   };
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Path to Key Store",
      displayPosition = 30,
      group = "#0"
   )
   public String keyStorePath = "";
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 40,
      group = "#0"
   )
   public CredentialValue keyStorePassword = () -> {
      return "";
   };

   public void init(Stage.Context context, String groupName, String prefix, List issues) {
      if (!this.trustStorePath.isEmpty()) {
         if (Files.notExists(Paths.get(this.trustStorePath), new LinkOption[0])) {
            issues.add(context.createConfigIssue(groupName, prefix + "trustStorePath", Errors.HTTP_04, new Object[]{this.trustStorePath}));
         }

         try {
            if (this.trustStorePassword.get().isEmpty()) {
               issues.add(context.createConfigIssue(groupName, prefix + "trustStorePassword", Errors.HTTP_05, new Object[0]));
            }
         } catch (StageException var7) {
            issues.add(context.createConfigIssue(groupName, prefix + "trustStorePassword", Errors.HTTP_29, new Object[]{var7.toString()}));
         }
      }

      if (!this.keyStorePath.isEmpty()) {
         if (Files.notExists(Paths.get(this.keyStorePath), new LinkOption[0])) {
            issues.add(context.createConfigIssue(groupName, prefix + "keyStorePath", Errors.HTTP_04, new Object[]{this.keyStorePath}));
         }

         try {
            if (this.keyStorePassword.get().isEmpty()) {
               issues.add(context.createConfigIssue(groupName, prefix + "keyStorePassword", Errors.HTTP_05, new Object[0]));
            }
         } catch (StageException var6) {
            issues.add(context.createConfigIssue(groupName, prefix + "keyStorePassword", Errors.HTTP_29, new Object[]{var6.toString()}));
         }
      }

   }
}
