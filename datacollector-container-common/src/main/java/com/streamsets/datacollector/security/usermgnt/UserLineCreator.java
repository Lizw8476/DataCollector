package com.streamsets.datacollector.security.usermgnt;

import java.util.List;

public interface UserLineCreator {
   UserLine create(String var1, String var2, List var3, List var4, String var5);

   static UserLineCreator getMD5Creator() {
      return (user, email, groups, roles, password) -> {
         return new MD5UserLine(user, email, groups, roles, password);
      };
   }
}
