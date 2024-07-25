package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.main.UserGroupManager;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class UserGroupManagerInjector implements Factory<UserGroupManager> {
   public static final String USER_GROUP_MANAGER = "user-group-manager";
   private UserGroupManager userGroupManager;

   @Inject
   public UserGroupManagerInjector(HttpServletRequest request) {
      this.userGroupManager = (UserGroupManager)request.getServletContext().getAttribute("user-group-manager");
   }

   public UserGroupManager provide() {
      return this.userGroupManager;
   }

   public void dispose(UserGroupManager userGroupManager) {
   }
}
