package com.streamsets.datacollector.credential;

import com.streamsets.pipeline.api.credential.CredentialValue;

public class ClearCredentialValue implements CredentialValue {
   private final String value;

   public ClearCredentialValue(String value) {
      this.value = value;
   }

   public String get() {
      return this.value;
   }

   public String toString() {
      return "ClearCredentialValue{}";
   }
}
