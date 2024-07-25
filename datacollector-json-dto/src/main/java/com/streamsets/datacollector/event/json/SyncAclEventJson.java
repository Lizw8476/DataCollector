package com.streamsets.datacollector.event.json;

import com.streamsets.lib.security.acl.json.AclJson;

public class SyncAclEventJson implements EventJson {
   private AclJson acl;

   public AclJson getAcl() {
      return this.acl;
   }

   public void setAcl(AclJson acl) {
      this.acl = acl;
   }
}
