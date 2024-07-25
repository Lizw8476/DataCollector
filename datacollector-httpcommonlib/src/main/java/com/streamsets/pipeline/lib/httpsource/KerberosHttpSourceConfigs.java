package com.streamsets.pipeline.lib.httpsource;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class KerberosHttpSourceConfigs {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Use Kerberos with SPNEGO Authentication",
      description = "Use this stage as a service for Kerberos with SPEGNO authentication. Requires access to the krb5.conf file and the login.conf file.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public boolean spnegoEnabled = false;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Kerberos Realm",
      description = "Kerberos realm where the service is located",
      displayPosition = 41,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      dependsOn = "spnegoEnabled",
      triggeredByValue = {"true"}
   )
   public String kerberosRealm = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "HTTP-SPNEGO Principal",
      description = "HTTP service principal declared on the KDC.",
      displayPosition = 42,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      dependsOn = "spnegoEnabled",
      triggeredByValue = {"true"}
   )
   public String spnegoPrincipal = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Keytab file",
      description = "Path where to find the keytab that contains the entry of the HTTP-SPNEGO Principal.",
      displayPosition = 42,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      dependsOn = "spnegoEnabled",
      triggeredByValue = {"true"}
   )
   public String spnegoKeytabFilePath = "";

   public boolean isSpnegoEnabled() {
      return this.spnegoEnabled;
   }

   public String getKerberosRealm() {
      return this.kerberosRealm;
   }

   public String getSpnegoPrincipal() {
      return this.spnegoPrincipal;
   }

   public String getSpnegoKeytabFilePath() {
      return this.spnegoKeytabFilePath;
   }
}
