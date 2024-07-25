package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class CredentialsConfigBean {
   @ConfigDef(
      type = Type.STRING,
      required = false,
      label = "Kerberos Principal",
      group = "CREDENTIALS",
      displayMode = DisplayMode.BASIC
   )
   public String principal = "";
   @ConfigDef(
      type = Type.STRING,
      required = false,
      label = "Kerberos Keytab",
      group = "CREDENTIALS",
      displayMode = DisplayMode.BASIC
   )
   public String keytab = "";
}
