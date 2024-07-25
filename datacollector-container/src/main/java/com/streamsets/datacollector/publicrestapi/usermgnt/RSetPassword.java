package com.streamsets.datacollector.publicrestapi.usermgnt;

import com.streamsets.datacollector.restapi.rbean.lang.RBean;
import com.streamsets.datacollector.restapi.rbean.lang.RString;

public class RSetPassword extends RBean {
   private RString id = new RString();
   private RString resetToken = new RString();
   private RString password = new RString();

   public RString getId() {
      return this.id;
   }

   public void setId(RString id) {
      this.id = id;
   }

   public RString getResetToken() {
      return this.resetToken;
   }

   public RSetPassword setResetToken(RString resetToken) {
      this.resetToken = resetToken;
      return this;
   }

   public RString getPassword() {
      return this.password;
   }

   public RSetPassword setPassword(RString password) {
      this.password = password;
      return this;
   }
}
