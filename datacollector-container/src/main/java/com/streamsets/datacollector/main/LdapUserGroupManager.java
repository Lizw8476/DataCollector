package com.streamsets.datacollector.main;

import com.streamsets.datacollector.restapi.bean.UserJson;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.jetty.jaas.JAASRole;
import org.eclipse.jetty.jaas.JAASUserPrincipal;
import org.eclipse.jetty.security.LoginService;

public class LdapUserGroupManager implements UserGroupManager {
   private Map roleMapping;
   private List groupList = new ArrayList();

   public void setLoginService(LoginService loginService) {
   }

   public void setRoleMapping(Map roleMapping) {
      this.roleMapping = roleMapping;
      this.groupList = new ArrayList();
      this.groupList.add("all");
      this.groupList.addAll(roleMapping.keySet());
   }

   public List getUsers() {
      return Collections.emptyList();
   }

   public List getGroups() {
      return this.groupList;
   }

   public UserJson getUser(Principal userPrincipal) {
      JAASUserPrincipal jaasPrincipal = (JAASUserPrincipal)userPrincipal;
      Set principals = jaasPrincipal.getSubject().getPrincipals();
      List roles = new ArrayList();
      List groups = new ArrayList();
      groups.add("all");
      Iterator var6 = principals.iterator();

      while(true) {
         Set mappedRoles;
         do {
            do {
               Principal principal;
               do {
                  if (!var6.hasNext()) {
                     UserJson userJson = new UserJson();
                     userJson.setName(userPrincipal.getName());
                     userJson.setGroups(groups);
                     userJson.setRoles(roles);
                     return userJson;
                  }

                  principal = (Principal)var6.next();
               } while(!(principal instanceof JAASRole));

               groups.add(principal.getName());
               mappedRoles = (Set)this.roleMapping.get(principal.getName());
            } while(mappedRoles == null);
         } while(mappedRoles.isEmpty());

         Iterator var9 = mappedRoles.iterator();

         while(var9.hasNext()) {
            String mappedRole = (String)var9.next();
            if (!roles.contains(mappedRole)) {
               roles.add(mappedRole);
            }
         }
      }
   }
}
