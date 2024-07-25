package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;

public abstract class HttpConfigs {
   private static final String PORT_CONFIG = "port";
   private final String groupName;
   private final String configPrefix;

   public HttpConfigs(String groupName, String configPrefix) {
      this.groupName = groupName;
      this.configPrefix = configPrefix;
   }

   public abstract int getPort();

   public abstract int getMaxConcurrentRequests();

   public abstract List getAppIds();

   public abstract int getMaxHttpRequestSizeKB();

   public abstract boolean isTlsEnabled();

   public abstract boolean isAppIdViaQueryParamAllowed();

   public abstract TlsConfigBean getTlsConfigBean();

   public abstract boolean isApplicationIdEnabled();

   public boolean getNeedClientAuth() {
      return false;
   }

   public boolean useApiGateway() {
      return false;
   }

   public String getGatewayServiceName() {
      return null;
   }

   public boolean getNeedGatewayAuth() {
      return false;
   }

   public String getGatewaySecret() {
      return null;
   }

   public List init(Stage.Context context) {
      List issues = new ArrayList();
      if (!this.useApiGateway()) {
         this.validatePort(context, issues);
      }

      if (this.isTlsEnabled()) {
         this.validateSecurity(context, issues);
      }

      return issues;
   }

   void validatePort(Stage.Context context, List issues) {
      if (this.getPort() >= 1 && this.getPort() <= 65535) {
         try {
            ServerSocket ss = new ServerSocket(this.getPort());
            ss.close();
         } catch (Exception var4) {
            issues.add(context.createConfigIssue(this.groupName, this.configPrefix + "port", HttpServerErrors.HTTP_SERVER_ORIG_01, new Object[]{var4.toString()}));
         }
      } else {
         issues.add(context.createConfigIssue(this.groupName, this.configPrefix + "port", HttpServerErrors.HTTP_SERVER_ORIG_00, new Object[0]));
      }

   }

   void validateSecurity(Stage.Context context, List issues) {
      TlsConfigBean tlsConfigBean = this.getTlsConfigBean();
      tlsConfigBean.init(context, "TLS", this.configPrefix + "tlsConfigBean.", issues);
   }

   public void destroy() {
   }
}
