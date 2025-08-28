package com.streamsets.datacollector.restapi.rbean.usermgnt;

import com.streamsets.datacollector.restapi.rbean.lang.RBean;
import com.streamsets.datacollector.restapi.rbean.lang.RString;

//import java.security.acl.Group;
import java.util.ArrayList;
import java.util.List;

public class RUser extends RBean {
   private RString id = new RString();
   private RString email = new RString();
   private List<RString> groups = new ArrayList();
   private List<RString> roles = new ArrayList();

   public RString getId() {
      return this.id;
   }

   public void setId(RString id) {
      this.id = id;
   }

   public RString getEmail() {
      return this.email;
   }

   public RUser setEmail(RString email) {
      this.email = email;
      return this;
   }

   public List<RString> getGroups() {
      return this.groups;
   }

   public RUser setGroups(List groups) {
      this.groups = groups;
      return this;
   }

   public List<RString> getRoles() {
      return this.roles;
   }

   public RUser setRoles(List roles) {
      this.roles = roles;
      return this;
   }
}
