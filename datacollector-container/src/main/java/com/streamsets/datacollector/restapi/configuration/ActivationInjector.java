package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.activation.Activation;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class ActivationInjector implements Factory<Activation> {
   public static final String ACTIVATION = "activation";
   private Activation activation;

   @Inject
   public ActivationInjector(HttpServletRequest request) {
      this.activation = (Activation)request.getServletContext().getAttribute("activation");
   }

   public Activation provide() {
      return this.activation;
   }

   public void dispose(Activation activation) {
   }
}
