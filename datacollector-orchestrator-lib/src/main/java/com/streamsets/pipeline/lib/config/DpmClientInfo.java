package com.streamsets.pipeline.lib.config;

import java.util.Map;

public interface DpmClientInfo {
   String RUNTIME_INFO_ATTRIBUTE_KEY = DpmClientInfo.class.getSimpleName();

   String getDpmBaseUrl();

   Map getHeaders();

   void setDpmBaseUrl(String var1);
}
