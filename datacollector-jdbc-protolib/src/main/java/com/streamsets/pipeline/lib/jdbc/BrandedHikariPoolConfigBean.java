package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;

public abstract class BrandedHikariPoolConfigBean extends HikariPoolConfigBean {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Credentials",
      displayPosition = 15,
      group = "JDBC"
   )
   public boolean useCredentials = true;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Username",
      displayPosition = 110,
      group = "CREDENTIALS"
   )
   public CredentialValue username;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      dependsOn = "useCredentials",
      triggeredByValue = {"true"},
      label = "Password",
      displayPosition = 120,
      group = "CREDENTIALS"
   )
   public CredentialValue password;

   public abstract DatabaseVendor getVendor();

   public CredentialValue getUsername() {
      return this.username;
   }

   public CredentialValue getPassword() {
      return this.password;
   }

   public boolean useCredentials() {
      return this.useCredentials;
   }
}
