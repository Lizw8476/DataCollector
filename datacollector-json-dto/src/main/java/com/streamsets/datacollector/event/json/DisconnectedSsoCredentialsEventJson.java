package com.streamsets.datacollector.event.json;

import com.streamsets.datacollector.event.dto.DisconnectedSsoCredentialsEvent;

import java.util.ArrayList;
import java.util.List;

public class DisconnectedSsoCredentialsEventJson implements EventJson {
   private List<DisconnectedSsoCredentialsEvent.Entry> entries = new ArrayList();

   public void setEntries(List<DisconnectedSsoCredentialsEvent.Entry> entries) {
      this.entries = entries;
   }

   public List<DisconnectedSsoCredentialsEvent.Entry> getEntries() {
      return this.entries;
   }

   public static class EntryJson {
      private String userNameSha;
      private String passwordHash;
      private List<String> roles = new ArrayList();
      private List<String> groups;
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

      public List<String> getGroups() {
         return this.groups;
      }

      public void setGroups(List<String> groups) {
         this.groups = groups;
      }
   }
}
