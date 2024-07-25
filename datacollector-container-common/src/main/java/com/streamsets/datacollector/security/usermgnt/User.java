package com.streamsets.datacollector.security.usermgnt;

import java.util.List;

public class User {
   private final UserLine userLine;

   public User(UserLine userLine) {
      this.userLine = userLine;
   }

   public String getUser() {
      return this.userLine.getUser();
   }

   public String getEmail() {
      return this.userLine.getEmail();
   }

   public List<String> getGroups() {
      return this.userLine.getGroups();
   }

   public List<String> getRoles() {
      return this.userLine.getRoles();
   }
}
