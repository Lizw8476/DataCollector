package com.streamsets.datacollector.security.usermgnt;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

public class NoOpUsersManager implements UsersManager {
   public String create(String user, String email, List groups, List roles) throws IOException {
      return null;
   }

   public User get(String user) throws IOException {
      return null;
   }

   public String resetPassword(String user) throws IOException {
      return null;
   }

   public void setPasswordFromReset(String user, String resetPassword, String password) throws IOException {
   }

   public void changePassword(String user, String oldPassword, String newPassword) throws IOException {
   }

   public boolean verifyPassword(String user, String password) throws IOException {
      return false;
   }

   public void delete(String user) throws IOException {
   }

   public void update(String user, String email, List groups, List roles) throws IOException {
   }

   public List listUsers() throws IOException {
      return Collections.emptyList();
   }

   public List listGroups() throws IOException {
      return Collections.emptyList();
   }
}
