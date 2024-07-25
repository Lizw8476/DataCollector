package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.security.usermgnt.UsersManager;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class UsersManagerInjector implements Factory<UsersManager> {
   public static final String USERS_MANAGER = "users-manager";
   private UsersManager usersManager;

   @Inject
   public UsersManagerInjector(HttpServletRequest request) {
      this.usersManager = (UsersManager)request.getServletContext().getAttribute("users-manager");
   }

   public UsersManager provide() {
      return this.usersManager;
   }

   public void dispose(UsersManager usersManager) {
   }
}
