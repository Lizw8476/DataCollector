package com.streamsets.datacollector.restapi.rbean.usermgnt;

import com.streamsets.datacollector.restapi.rbean.lang.RBean;
import com.streamsets.datacollector.restapi.rbean.lang.RString;

public class RChangePassword extends RBean {
   private RString id = new RString();
   private RString oldPassword = new RString();
   private RString newPassword = new RString();

   public RString getId() {
      return this.id;
   }

   public void setId(RString id) {
      this.id = id;
   }

   public RString getOldPassword() {
      return this.oldPassword;
   }

   public RChangePassword setOldPassword(RString oldPassword) {
      this.oldPassword = oldPassword;
      return this;
   }

   public RString getNewPassword() {
      return this.newPassword;
   }

   public RChangePassword setNewPassword(RString newPassword) {
      this.newPassword = newPassword;
      return this;
   }
}
