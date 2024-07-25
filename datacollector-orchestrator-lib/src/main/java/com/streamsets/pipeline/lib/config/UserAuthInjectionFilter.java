package com.streamsets.pipeline.lib.config;

import java.util.function.Supplier;
import javax.ws.rs.client.ClientRequestContext;
import javax.ws.rs.client.ClientRequestFilter;

public class UserAuthInjectionFilter implements ClientRequestFilter {
   private final Supplier userAuthSupplier;
   private volatile String userAuth;

   public UserAuthInjectionFilter(Supplier userAuthSupplier) {
      this.userAuthSupplier = userAuthSupplier;
   }

   public void filter(ClientRequestContext rc) {
      if (this.userAuth == null) {
         synchronized(this) {
            if (this.userAuth == null) {
               this.userAuth = (String)this.userAuthSupplier.get();
            }
         }
      }

      rc.getHeaders().add("X-SS-User-Auth-Token", this.userAuth);
   }
}
