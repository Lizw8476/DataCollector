package com.streamsets.datacollector.restapi.bean;

import com.streamsets.lib.security.http.SSOPrincipal;
import java.util.ArrayList;
import java.util.List;

public class UserJson {
   private String name;
   private String email;
   private List<String> roles;
   private List<String> groups;

   public UserJson() {
   }

   public UserJson(SSOPrincipal ssoPrincipal) {
      this.name = ssoPrincipal.getName();
      this.roles = new ArrayList(ssoPrincipal.getRoles());
      this.groups = new ArrayList(ssoPrincipal.getGroups());
      this.email = ssoPrincipal.getEmail();
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getEmail() {
      return this.email;
   }

   public void setEmail(String email) {
      this.email = email;
   }

   public List<String> getRoles() {
      return this.roles;
   }

   public void setRoles(List<String> roles) {
      this.roles = roles;
   }

   public List<String> getGroups() {
      return this.groups;
   }

   public void setGroups(List<String> groups) {
      this.groups = groups;
   }
}
