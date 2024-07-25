package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class ConnectionPropertyBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      displayPosition = 10,
      group = "JDBC"
   )
   public String key;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Value",
      displayPosition = 20,
      group = "JDBC"
   )
   public CredentialValue value;
}
