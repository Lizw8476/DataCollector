package com.streamsets.lib.security.acl.dto;

public enum Action {
   READ,
   WRITE,
   EXECUTE;

   // $FF: synthetic method
   private static Action[] $values() {
      return new Action[]{READ, WRITE, EXECUTE};
   }
}
