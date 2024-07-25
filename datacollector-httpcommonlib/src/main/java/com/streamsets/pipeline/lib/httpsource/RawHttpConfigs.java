package com.streamsets.pipeline.lib.httpsource;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RawHttpConfigs extends CommonHttpConfigs {
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Application ID",
      description = "Only HTTP request presenting this token will be accepted",
      displayPosition = 20,
      group = "HTTP"
   )
   public CredentialValue appId = () -> {
      return "";
   };

   public List getAppIds() {
      return new ArrayList(Arrays.asList(this.appId));
   }

   public boolean isApplicationIdEnabled() {
      return true;
   }
}
