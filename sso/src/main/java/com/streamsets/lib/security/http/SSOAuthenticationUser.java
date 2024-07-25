package com.streamsets.lib.security.http;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import java.security.Principal;
import java.util.Collections;
import javax.security.auth.Subject;
import javax.servlet.ServletRequest;
import org.eclipse.jetty.server.UserIdentity;

public class SSOAuthenticationUser implements org.eclipse.jetty.server.Authentication.User {
   private final SSOPrincipal principal;
   private final String id;
   private volatile boolean valid;
   private long validationTime;

   public SSOAuthenticationUser(SSOPrincipal principal) {
      Utils.checkNotNull(principal, "principal");
      this.principal = principal;
      this.id = (String)Utils.checkNotNull(principal.getTokenStr(), "principal.tokenStr");
      this.valid = true;
      this.validationTime = System.currentTimeMillis();
   }

   public String getAuthMethod() {
      return "SS-SSO";
   }

   public UserIdentity getUserIdentity() {
      return new UserIdentity() {
         public Subject getSubject() {
            return new Subject(true, ImmutableSet.of(SSOAuthenticationUser.this.principal), Collections.emptySet(), Collections.emptySet());
         }

         public Principal getUserPrincipal() {
            return SSOAuthenticationUser.this.principal;
         }

         public boolean isUserInRole(String s, UserIdentity.Scope scope) {
            return SSOAuthenticationUser.this.principal.getRoles().contains(s);
         }
      };
   }

   public boolean isUserInRole(UserIdentity.Scope scope, String s) {
      return this.principal.getRoles().contains(s);
   }

   public void logout() {
      this.logout(null);
   }

   public SSOPrincipal getSSOUserPrincipal() {
      return this.principal;
   }

   public boolean isValid() {
      return this.valid && System.currentTimeMillis() < Math.abs(this.principal.getExpires());
   }

   public long getValidationTime() {
      return this.validationTime;
   }

   public int hashCode() {
      return this.id.hashCode();
   }

   public boolean equals(Object obj) {
      boolean eq = false;
      if (obj != null && obj instanceof SSOAuthenticationUser) {
         eq = this.id.equals(((SSOAuthenticationUser)obj).id);
      }

      return eq;
   }

   public org.eclipse.jetty.server.Authentication logout(ServletRequest request) {
      this.valid = false;
      return null;
   }
}
