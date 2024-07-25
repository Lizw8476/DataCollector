package com.streamsets.datacollector.restapi.rbean.usermgnt;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.datacollector.restapi.rbean.lang.RBean;
import com.streamsets.datacollector.restapi.rbean.lang.RBoolean;
import com.streamsets.datacollector.restapi.rbean.lang.RString;

public class RResetPasswordLink extends RBean {
   private RString link = new RString();
   private RBoolean sentByEmail = new RBoolean(false);

   @JsonIgnore
   public RString getId() {
      return null;
   }

   public void setId(RString id) {
   }

   public RString getLink() {
      return this.link;
   }

   public RResetPasswordLink setLink(RString link) {
      this.link = link;
      return this;
   }

   public RBoolean getSentByEmail() {
      return this.sentByEmail;
   }

   public RResetPasswordLink setSentByEmail(RBoolean sentByEmail) {
      this.sentByEmail = sentByEmail;
      return this;
   }
}
