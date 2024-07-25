package com.streamsets.pipeline.lib.connection.cassandra;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class CredentialsConfig {
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 10,
      group = "CREDENTIALS"
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 20,
      group = "CREDENTIALS"
   )
   public CredentialValue password = () -> {
      return "";
   };
}
