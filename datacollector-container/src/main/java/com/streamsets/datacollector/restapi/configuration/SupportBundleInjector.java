package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.bundles.SupportBundleManager;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class SupportBundleInjector implements Factory<SupportBundleManager> {
   public static final String SUPPORT_BUNDLE_MANAGER = "support-bundle-manager";
   private SupportBundleManager supportBundleManager;

   @Inject
   public SupportBundleInjector(HttpServletRequest request) {
      this.supportBundleManager = (SupportBundleManager)request.getServletContext().getAttribute("support-bundle-manager");
   }

   public SupportBundleManager provide() {
      return this.supportBundleManager;
   }

   public void dispose(SupportBundleManager manager) {
   }
}
