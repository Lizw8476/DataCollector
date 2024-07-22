package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import org.glassfish.hk2.api.Factory;

import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;

public class FragmentStoreInjector implements Factory<FragmentStoreTask> {
   public static final String FRAGMENT_STORE = "fragment-store";
   private FragmentStoreTask store;

   @Inject
   public FragmentStoreInjector(HttpServletRequest request) {
      this.store = (FragmentStoreTask)request.getServletContext().getAttribute(FRAGMENT_STORE);
   }

   public FragmentStoreTask provide() {
      return this.store;
   }

   public void dispose(FragmentStoreTask fragmentStore) {
   }
}
