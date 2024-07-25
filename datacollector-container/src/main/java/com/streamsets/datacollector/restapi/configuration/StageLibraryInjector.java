package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class StageLibraryInjector implements Factory<StageLibraryTask> {
   public static final String STAGE_LIBRARY = "stage-library";
   private StageLibraryTask library;

   @Inject
   public StageLibraryInjector(HttpServletRequest request) {
      this.library = (StageLibraryTask)request.getServletContext().getAttribute("stage-library");
   }

   public StageLibraryTask provide() {
      return this.library;
   }

   public void dispose(StageLibraryTask library) {
   }
}
