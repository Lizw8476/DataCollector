package com.streamsets.datacollector.main;

import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.security.usermgnt.User;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import java.io.IOException;
import java.security.Principal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.eclipse.jetty.security.LoginService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FileUserGroupManager implements UserGroupManager {
   private static final Logger LOG = LoggerFactory.getLogger(FileUserGroupManager.class);
   private final UsersManager usersManager;

   public FileUserGroupManager(UsersManager usersManager) {
      this.usersManager = usersManager;
   }

   public void setLoginService(LoginService loginService) {
   }

   public void setRoleMapping(Map roleMapping) {
   }

   UsersManager getUsersManager() {
      return this.usersManager;
   }

   public List getUsers() {
      UsersManager mgr = this.getUsersManager();

      try {
         return mgr == null ? Collections.emptyList() : (List)mgr.listUsers().stream().map((u) -> {
            return this.toUserJson(u);
         }).collect(Collectors.toList());
      } catch (IOException var3) {
         throw new RuntimeException("Cannot happen: " + var3, var3);
      }
   }

   public List getGroups() {
      UsersManager mgr = this.getUsersManager();

      try {
         return mgr == null ? Collections.emptyList() : mgr.listGroups();
      } catch (IOException var3) {
         throw new RuntimeException("Cannot happen: " + var3, var3);
      }
   }

   public UserJson getUser(Principal principal) {
      UsersManager mgr = this.getUsersManager();

      try {
         return mgr == null ? null : this.toUserJson(mgr.get(principal.getName()));
      } catch (IOException var4) {
         throw new RuntimeException("Cannot happen: " + var4, var4);
      }
   }

   UserJson toUserJson(User user) {
      UserJson userJson = null;
      if (user != null) {
         userJson = new UserJson();
         userJson.setName(user.getUser());
         userJson.setGroups(user.getGroups());
         userJson.setRoles(user.getRoles());
      }

      return userJson;
   }
}
