package com.streamsets.pipeline.lib.httpsource;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.tls.CredentialValueBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HttpSourceConfigs extends CommonHttpConfigs {
   @ConfigDefBean(
      groups = {"HTTP"}
   )
   public KerberosHttpSourceConfigs spnegoConfigBean = new KerberosHttpSourceConfigs();
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "List of Application IDs",
      description = "HTTP requests must contain one of the listed application IDs. If none are listed, HTTP requests do not require an application ID.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ListBeanModel
   public List appIds = new ArrayList(Arrays.asList(new CredentialValueBean()));
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Basic Authentication Users",
      description = "User names and passwords for basic authentication. If none specified, basic authentication is disabled. It can be used only if the TLS option is enabled.",
      displayPosition = 1380,
      displayMode = DisplayMode.BASIC,
      group = "TLS",
      dependsOn = "tlsConfigBean.tlsEnabled",
      triggeredByValue = {"true"}
   )
   @ListBeanModel
   public List basicAuthUsers = new ArrayList();

   public List getAppIds() {
      return this.appIds;
   }

   public boolean isApplicationIdEnabled() {
      return this.appIds != null && this.appIds.size() > 0 && ((CredentialValueBean)this.appIds.get(0)).get().length() > 0;
   }

   public List getBasicAuthUsers() {
      return this.basicAuthUsers;
   }

   public KerberosHttpSourceConfigs getSpnegoConfigBean() {
      return this.spnegoConfigBean;
   }
}
