package com.streamsets.datacollector.security.usermgnt;

import java.io.IOException;
import java.util.List;

public interface UsersManager {
   String create(String var1, String var2, List var3, List var4) throws IOException;

   User get(String var1) throws IOException;

   String resetPassword(String var1) throws IOException;

   void setPasswordFromReset(String var1, String var2, String var3) throws IOException;

   void changePassword(String var1, String var2, String var3) throws IOException;

   boolean verifyPassword(String var1, String var2) throws IOException;

   void delete(String var1) throws IOException;

   void update(String var1, String var2, List var3, List var4) throws IOException;

   List<User> listUsers() throws IOException;

   List<String> listGroups() throws IOException;
}
