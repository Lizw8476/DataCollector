package com.streamsets.datacollector.security;

public class MapRLoginUgiProviderFactory extends LoginUgiProviderFactory {
   public static final LoginUgiProvider LOGIN_UGI_PROVIDER = new MapRLoginUgiProvider();

   public LoginUgiProvider createLoginUgiProvider() {
      return LOGIN_UGI_PROVIDER;
   }
}
