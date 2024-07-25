package com.streamsets.datacollector.activation;

import com.streamsets.datacollector.main.RuntimeInfo;

public class NopActivation implements Activation {
   public void init(RuntimeInfo runtimeInfo) {
   }

   public boolean isEnabled() {
      return false;
   }

   public Activation.Info getInfo() {
      return null;
   }

   public void setActivationKey(String activationKey) {
   }
}
