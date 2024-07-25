package com.streamsets.pipeline.lib.connection.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class CredentialsConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "USER",
      label = "Authentication Mode",
      description = "Use bucket authentication for Couchbase 4. Use user authentication for Couchbase 5 or later",
      displayPosition = 10,
      group = "CREDENTIALS"
   )
   @ValueChooserModel(AuthenticationTypeChooserValues.class)
   public AuthenticationType version;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Bucket Password",
      displayPosition = 20,
      description = "Bucket password",
      dependsOn = "version",
      triggeredByValue = {"BUCKET"},
      group = "CREDENTIALS"
   )
   public CredentialValue bucketPassword;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "User Name",
      displayPosition = 30,
      description = "Couchbase user name",
      dependsOn = "version",
      triggeredByValue = {"USER"},
      group = "CREDENTIALS"
   )
   public CredentialValue userName;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 40,
      description = "Couchbase user password",
      dependsOn = "version",
      triggeredByValue = {"USER"},
      group = "CREDENTIALS"
   )
   public CredentialValue userPassword;

   public CredentialsConfig() {
      this.version = AuthenticationType.USER;
   }
}
