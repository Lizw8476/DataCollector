package com.streamsets.datacollector.event.dto;

import javax.management.relation.Role;
import java.util.ArrayList;
import java.util.List;

public class DisconnectedSsoCredentialsEvent implements Event {
   private List<Entry> entries = new ArrayList();

   public void setEntries(List<Entry> entries) {
      this.entries = entries;
   }

   public List<Entry> getEntries() {
      return this.entries;
   }

   public static class Entry {
      private String userNameSha;
      private String passwordHash;
      private List<String> roles = new ArrayList();
      private List<String> groups;

      public List<String> getGroups() {
         return this.groups;
      }

      public void setGroups(List<String> groups) {
         this.groups = groups;
      }

      public String getUserNameSha() {
         return this.userNameSha;
      }

      public void setUserNameSha(String userNameSha) {
         this.userNameSha = userNameSha;
      }

      public String getPasswordHash() {
         return this.passwordHash;
      }

      public void setPasswordHash(String passwordHash) {
         this.passwordHash = passwordHash;
      }

      public List<String> getRoles() {
         return this.roles;
      }

      public void setRoles(List<String> roles) {
         this.roles = roles;
      }
   }
}
