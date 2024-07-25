package com.streamsets.datacollector.event.dto;

import com.streamsets.lib.security.acl.dto.Acl;

public class SyncAclEvent implements Event {
   private Acl acl;

   public Acl getAcl() {
      return this.acl;
   }

   public void setAcl(Acl acl) {
      this.acl = acl;
   }
}
