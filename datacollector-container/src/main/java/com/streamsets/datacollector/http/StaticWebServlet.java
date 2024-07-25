package com.streamsets.datacollector.http;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.servlet.DefaultServlet;

public class StaticWebServlet extends DefaultServlet {
   private static final String HEADLESS_URL = "/headless.html";
   private static final String HEADLESS_URL_TEMPLATE = "/headless.html?url={}";
   private static final String ASSETS_FOLDER = "/assets/";
   private final RuntimeInfo runtimeInfo;

   public StaticWebServlet(RuntimeInfo runtimeInfo, Configuration conf) {
      this.runtimeInfo = runtimeInfo;
   }

   protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
      if (this.runtimeInfo.isDPMEnabled() && this.runtimeInfo.isStaticWebDisabled() && !request.getPathInfo().contains("/headless.html") && !request.getPathInfo().contains("/assets/")) {
         String controlHubUrl = ((DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY)).getDpmBaseUrl();
         String headlessHelperUrl = Utils.format("/headless.html?url={}", new Object[]{controlHubUrl});
         response.sendRedirect(headlessHelperUrl);
      } else {
         super.doGet(request, response);
      }

   }
}
