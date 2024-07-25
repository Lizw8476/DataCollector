package com.streamsets.lib.security.http;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SSOPrincipalJson implements SSOPrincipal {
   private String tokenStr;
   private String issuerUrl;
   private long expires;
   private String principalId;
   private String principalName;
   private String organizationId;
   private String organizationName;
   private String email;
   private Set roles = new HashSet();
   private Set groups = new HashSet();
   private boolean app;
   private Map attributes = new HashMap();
   private boolean locked;
   private static final ThreadLocal REQUEST_IP_ADDRESS_TL = new ThreadLocal();

   public String getTokenStr() {
      return this.tokenStr;
   }

   public void setTokenStr(String tokenStr) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.tokenStr = tokenStr;
   }

   public long getExpires() {
      return this.expires;
   }

   public void setExpires(long expires) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.expires = expires;
   }

   public String getIssuerUrl() {
      return this.issuerUrl;
   }

   public void setIssuerUrl(String issuerUrl) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.issuerUrl = issuerUrl;
   }

   @JsonIgnore
   public String getName() {
      return this.getPrincipalId();
   }

   public String getPrincipalId() {
      return this.principalId;
   }

   public void setPrincipalId(String userId) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.principalId = userId;
   }

   public String getPrincipalName() {
      return this.principalName;
   }

   public void setPrincipalName(String principalName) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.principalName = principalName;
   }

   public String getOrganizationId() {
      return this.organizationId;
   }

   public void setOrganizationId(String organizationId) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.organizationId = organizationId;
   }

   public String getOrganizationName() {
      return this.organizationName;
   }

   public void setOrganizationName(String organizationName) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.organizationName = organizationName;
   }

   public String getEmail() {
      return this.email;
   }

   public void setEmail(String email) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.email = email;
   }

   public Set getRoles() {
      return this.roles;
   }

   public Set getGroups() {
      return this.groups;
   }

   public boolean isApp() {
      return this.app;
   }

   public void setApp(boolean app) {
      Utils.checkState(!this.locked, Utils.formatL("Principal '{}' already locked", new Object[0]));
      this.app = app;
   }

   static void resetRequestIpAddress() {
      REQUEST_IP_ADDRESS_TL.remove();
   }

   void setRequestIpAddress(String ipAddress) {
      REQUEST_IP_ADDRESS_TL.set(ipAddress);
   }

   @JsonIgnore
   public String getRequestIpAddress() {
      return (String)REQUEST_IP_ADDRESS_TL.get();
   }

   public Map getAttributes() {
      return this.attributes;
   }

   public void lock() {
      this.locked = true;
      this.roles = (Set)(this.roles == null ? Collections.emptySet() : ImmutableSet.copyOf(this.roles));
      this.attributes = (Map)(this.attributes == null ? Collections.emptyMap() : ImmutableMap.copyOf(this.attributes));
      this.groups = (Set)(this.groups == null ? Collections.emptySet() : ImmutableSet.copyOf(this.groups));
   }

   @JsonIgnore
   public boolean isLocked() {
      return this.locked;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o == null) {
         return false;
      } else if (o instanceof SSOPrincipalJson) {
         SSOPrincipalJson that = (SSOPrincipalJson)o;
         return this.getName().equals(that.getName());
      } else {
         return false;
      }
   }

   public int hashCode() {
      return this.getName() == null ? 0 : this.getName().hashCode();
   }
}
