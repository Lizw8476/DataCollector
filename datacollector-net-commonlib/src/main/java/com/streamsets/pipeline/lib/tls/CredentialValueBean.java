package com.streamsets.pipeline.lib.tls;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class CredentialValueBean implements CredentialValue {
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "",
      displayPosition = 20
   )
   public CredentialValue credential;

   public CredentialValueBean(String credential) {
      this.credential = () -> {
         return credential;
      };
   }

   public CredentialValueBean() {
      this.credential = () -> {
         return "";
      };
   }

   public String get() throws StageException {
      return this.credential.get();
   }
}
