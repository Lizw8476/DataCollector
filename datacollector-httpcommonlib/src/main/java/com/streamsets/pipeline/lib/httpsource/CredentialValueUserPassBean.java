package com.streamsets.pipeline.lib.httpsource;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class CredentialValueUserPassBean implements CredentialValue {
   @ConfigDef(
      required = true,
      label = "Username",
      type = Type.STRING,
      defaultValue = "",
      displayPosition = 10
   )
   public String username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Password",
      displayPosition = 10
   )
   public CredentialValue password;

   public CredentialValueUserPassBean(String username, String password) {
      this.password = () -> {
         return password;
      };
      this.username = username;
   }

   public CredentialValueUserPassBean() {
      this.password = () -> {
         return "";
      };
      this.username = "";
   }

   public String get() throws StageException {
      return this.password.get();
   }

   public String getUsername() throws StageException {
      return this.username;
   }
}
