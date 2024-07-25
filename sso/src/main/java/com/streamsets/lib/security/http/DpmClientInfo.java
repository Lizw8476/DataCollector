package com.streamsets.lib.security.http;

import java.util.Map;

public interface DpmClientInfo {
   String RUNTIME_INFO_ATTRIBUTE_KEY = DpmClientInfo.class.getSimpleName();

   String getDpmBaseUrl();

   Map<String, String> getHeaders();

   void setDpmBaseUrl(String var1);
}
