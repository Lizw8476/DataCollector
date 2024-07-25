package com.streamsets.datacollector.runner;

import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.List;

public class UserContext implements Stage.UserContext {
   private final String user;
   private final List groups;
   private final String email;
   private boolean isDpmEnabled;
   private boolean isAliasEnabled;

   public UserContext(String user, boolean isDpmEnabled, boolean isAliasEnabled, List groups, String email) {
      this.user = user;
      this.isDpmEnabled = isDpmEnabled;
      this.isAliasEnabled = isAliasEnabled;
      this.groups = groups;
      this.email = email;
   }

   public List getGroups() {
      return this.groups;
   }

   public String getUser() {
      return this.user;
   }

   public String getEmail() {
      return this.email;
   }

   public String getAliasName() {
      String userId = this.getUser();
      if (this.isDpmEnabled && this.isAliasEnabled) {
         int atCharPosition = userId.indexOf("@");
         if (atCharPosition == -1) {
            throw new StageException(ContainerError.CONTAINER_01906, new Object[0]);
         } else {
            return userId.substring(0, atCharPosition);
         }
      } else {
         return userId;
      }
   }
}
