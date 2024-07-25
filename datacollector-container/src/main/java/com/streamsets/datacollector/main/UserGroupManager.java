package com.streamsets.datacollector.main;

import com.streamsets.datacollector.restapi.bean.UserJson;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.eclipse.jetty.security.LoginService;

public interface UserGroupManager {
   String ALL_GROUP = "all";

   void setLoginService(LoginService var1);

   void setRoleMapping(Map var1);

   List getUsers();

   List getGroups();

   UserJson getUser(Principal var1);
}
