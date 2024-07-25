package com.streamsets.datacollector.activation;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import java.security.Principal;
import java.util.Set;
import javax.security.auth.Subject;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import org.eclipse.jetty.security.Authenticator;
import org.eclipse.jetty.security.ServerAuthException;
import org.eclipse.jetty.server.Authentication;
import org.eclipse.jetty.server.UserIdentity;

public class ActivationAuthenticator implements Authenticator {
   private final Authenticator authenticator;
   private final Activation activation;
   static final Set TRIAL_ALLOWED_ROLES = ImmutableSet.of("user", "guest", "datacollector:guest");
   static final Set NO_TRIAL_ALLOWED_ROLES = ImmutableSet.of("user");

   public ActivationAuthenticator(Authenticator authenticator, Activation activation) {
      Utils.checkNotNull(authenticator, "authenticator");
      Utils.checkNotNull(activation, "activation");
      this.authenticator = authenticator;
      this.activation = activation;
   }

   public void setConfiguration(Authenticator.AuthConfiguration configuration) {
      this.authenticator.setConfiguration(configuration);
   }

   public String getAuthMethod() {
      return this.authenticator.getAuthMethod();
   }

   public void prepareRequest(ServletRequest request) {
      this.authenticator.prepareRequest(request);
   }

   public Authentication validateRequest(ServletRequest request, ServletResponse response, boolean mandatory) throws ServerAuthException {
      Authentication authentication = this.authenticator.validateRequest(request, response, mandatory);
      if (authentication instanceof Authentication.User) {
         Activation.Info activationInfo = this.activation.getInfo();
         if (this.activation.isEnabled() && !activationInfo.isValid()) {
            boolean hasTrial = activationInfo.getExpiration() > 0L;
            authentication = new ExpiredActivationUser((Authentication.User)authentication, hasTrial ? TRIAL_ALLOWED_ROLES : NO_TRIAL_ALLOWED_ROLES);
         }
      }

      return (Authentication)authentication;
   }

   public boolean secureResponse(ServletRequest request, ServletResponse response, boolean mandatory, Authentication.User validatedUser) throws ServerAuthException {
      return this.authenticator.secureResponse(request, response, mandatory, validatedUser);
   }

   static class ExpiredActivationUser implements Authentication.User {
      private final Authentication.User user;
      private final Set allowedRoles;

      public ExpiredActivationUser(Authentication.User user, Set allowedRoles) {
         this.user = user;
         this.allowedRoles = allowedRoles;
      }

      public String getAuthMethod() {
         return this.user.getAuthMethod();
      }

      public UserIdentity getUserIdentity() {
         final UserIdentity userIdentity = this.user.getUserIdentity();
         return new UserIdentity() {
            public Subject getSubject() {
               return userIdentity.getSubject();
            }

            public Principal getUserPrincipal() {
               return userIdentity.getUserPrincipal();
            }

            public boolean isUserInRole(String role, UserIdentity.Scope scope) {
               return ExpiredActivationUser.this.isUserInRole(scope, role);
            }
         };
      }

      public boolean isUserInRole(UserIdentity.Scope scope, String role) {
         if (this.allowedRoles.contains(role)) {
            return true;
         } else {
            return "admin-activation".equals(role) && (this.user.isUserInRole(scope, "admin") || this.user.isUserInRole(scope, "datacollector:admin"));
         }
      }

      public void logout() {
         this.logout(null);
      }

      public Authentication logout(ServletRequest request) {
         return this.user.logout(request);
      }
   }
}
