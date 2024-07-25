package com.streamsets.lib.security.acl.json;

public enum ActionJson {
   READ,
   WRITE,
   EXECUTE;

   // $FF: synthetic method
   private static ActionJson[] $values() {
      return new ActionJson[]{READ, WRITE, EXECUTE};
   }
}
