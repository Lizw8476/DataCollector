package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum AuthenticationType implements Label {
   NONE("None"),
   BASIC("Basic"),
   DIGEST("Digest"),
   UNIVERSAL("Universal"),
   OAUTH("OAuth"),
   KERBEROS_SPNEGO("Kerberos/SPNEGO");

   private final String label;

   private AuthenticationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public boolean isOneOf(AuthenticationType... types) {
      if (types == null) {
         return false;
      } else {
         AuthenticationType[] var2 = types;
         int var3 = types.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            AuthenticationType t = var2[var4];
            if (this == t) {
               return true;
            }
         }

         return false;
      }
   }

   // $FF: synthetic method
   private static AuthenticationType[] $values() {
      return new AuthenticationType[]{NONE, BASIC, DIGEST, UNIVERSAL, OAUTH, KERBEROS_SPNEGO};
   }
}
