package com.streamsets.datacollector.activation;

import com.streamsets.datacollector.main.RuntimeInfo;
import java.util.List;
import java.util.Map;

public interface Activation {
   void init(RuntimeInfo var1);

   boolean isEnabled();

   Info getInfo();

   void setActivationKey(String var1);

   public interface Info {
      String getType();

      boolean isValid();

      long getFirstUse();

      long getExpiration();

      String getSdcId();

      String getUserInfo();

      List<String> getValidSdcIds();

      Map<String, Object> getAdditionalInfo();
   }
}
