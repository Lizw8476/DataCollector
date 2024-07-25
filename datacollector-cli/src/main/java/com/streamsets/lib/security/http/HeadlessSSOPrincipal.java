package com.streamsets.lib.security.http;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import javax.security.auth.Subject;

public class HeadlessSSOPrincipal implements SSOPrincipal {
   private final SSOPrincipal principal;
   private final boolean recovery;

   public static HeadlessSSOPrincipal createRecoveryPrincipal(String userId) {
      return new HeadlessSSOPrincipal(userId, Collections.emptySet(), true);
   }

   public HeadlessSSOPrincipal(String userId, Set groups) {
      this(userId, groups, false);
   }

   private HeadlessSSOPrincipal(String userId, Set groups, boolean recovery) {
      Utils.checkNotNull(userId, "userId cannot be NULL");
      Utils.checkNotNull(groups, "groups cannot be NULL");
      SSOPrincipalJson principal = new SSOPrincipalJson();
      principal.setPrincipalId(userId);
      principal.getGroups().addAll(groups);
      principal.lock();
      this.principal = principal;
      this.recovery = recovery;
   }

   public String getTokenStr() {
      return this.principal.getTokenStr();
   }

   public String getIssuerUrl() {
      return this.principal.getIssuerUrl();
   }

   public long getExpires() {
      return this.principal.getExpires();
   }

   public String getPrincipalId() {
      return this.principal.getPrincipalId();
   }

   public String getPrincipalName() {
      return this.principal.getPrincipalName();
   }

   public String getOrganizationId() {
      return this.principal.getOrganizationId();
   }

   public String getOrganizationName() {
      return this.principal.getOrganizationName();
   }

   public String getEmail() {
      return this.principal.getEmail();
   }

   public Set getRoles() {
      return this.principal.getRoles();
   }

   public Set getGroups() {
      return this.principal.getGroups();
   }

   public Map getAttributes() {
      return this.principal.getAttributes();
   }

   public boolean isApp() {
      return this.principal.isApp();
   }

   public String getRequestIpAddress() {
      return this.principal.getRequestIpAddress();
   }

   public boolean equals(Object another) {
      return this.principal.equals(another);
   }

   public String toString() {
      return this.principal.toString();
   }

   public int hashCode() {
      return this.principal.hashCode();
   }

   public String getName() {
      return this.principal.getName();
   }

   public boolean implies(Subject subject) {
      return this.principal.implies(subject);
   }

   public boolean isRecovery() {
      return this.recovery;
   }
}
