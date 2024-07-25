package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.store.PipelineStoreTask;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class PipelineStoreInjector implements Factory<PipelineStoreTask> {
   public static final String PIPELINE_STORE = "pipeline-store";
   private PipelineStoreTask store;

   @Inject
   public PipelineStoreInjector(HttpServletRequest request) {
      this.store = (PipelineStoreTask)request.getServletContext().getAttribute("pipeline-store");
   }

   public PipelineStoreTask provide() {
      return this.store;
   }

   public void dispose(PipelineStoreTask pipelineStore) {
   }
}
