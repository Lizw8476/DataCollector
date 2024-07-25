package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.main.RuntimeInfo;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class RuntimeInfoInjector implements Factory<RuntimeInfo> {
   public static final String RUNTIME_INFO = "runtime-info";
   private RuntimeInfo runtimeInfo;

   @Inject
   public RuntimeInfoInjector(HttpServletRequest request) {
      this.runtimeInfo = (RuntimeInfo)request.getServletContext().getAttribute("runtime-info");
   }

   public RuntimeInfo provide() {
      return this.runtimeInfo;
   }

   public void dispose(RuntimeInfo runtimeInfo) {
   }
}
