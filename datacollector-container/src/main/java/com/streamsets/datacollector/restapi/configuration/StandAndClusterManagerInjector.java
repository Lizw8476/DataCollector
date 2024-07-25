package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.execution.Manager;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class StandAndClusterManagerInjector implements Factory<Manager> {
   public static final String PIPELINE_MANAGER_MGR = "pipeline-manager";
   private Manager manager;

   @Inject
   public StandAndClusterManagerInjector(HttpServletRequest request) {
      this.manager = (Manager)request.getServletContext().getAttribute("pipeline-manager");
   }

   public Manager provide() {
      return this.manager;
   }

   public void dispose(Manager manager) {
   }
}
