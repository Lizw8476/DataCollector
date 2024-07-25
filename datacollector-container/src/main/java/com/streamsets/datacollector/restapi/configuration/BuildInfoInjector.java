package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.main.BuildInfo;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class BuildInfoInjector implements Factory<BuildInfo> {
   public static final String BUILD_INFO = "build-info";
   private BuildInfo buildInfo;

   @Inject
   public BuildInfoInjector(HttpServletRequest request) {
      this.buildInfo = (BuildInfo)request.getServletContext().getAttribute("build-info");
   }

   public BuildInfo provide() {
      return this.buildInfo;
   }

   public void dispose(BuildInfo buildInfo) {
   }
}
