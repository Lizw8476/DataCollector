package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class HadoopConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      displayPosition = 10
   )
   public String key;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Value",
      displayPosition = 20
   )
   public CredentialValue value;

   public HadoopConfigBean() {
   }

   public HadoopConfigBean(String key, CredentialValue value) {
      this.key = key;
      this.value = value;
   }

   public HadoopConfigBean(String key, String value) {
      this(key, () -> {
         return value;
      });
   }
}
