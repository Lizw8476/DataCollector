package com.streamsets.lib.security.http;

public interface Authentication {
   SSOPrincipal validateUserCredentials(String var1, String var2, String var3);

   void registerSession(SSOPrincipal var1);
}
