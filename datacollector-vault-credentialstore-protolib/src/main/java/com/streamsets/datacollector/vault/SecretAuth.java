package com.streamsets.datacollector.vault;

import com.google.api.client.util.Key;
import java.util.List;
import java.util.Map;

public class SecretAuth {
   @Key("client_token")
   private String clientToken;
   @Key
   private String accessor;
   @Key
   private List policies;
   @Key
   private Map metadata;
   @Key("lease_duration")
   private int leaseDuration;
   @Key
   private boolean renewable;

   public String getClientToken() {
      return this.clientToken;
   }

   public SecretAuth setClientToken(String clientToken) {
      this.clientToken = clientToken;
      return this;
   }

   public String getAccessor() {
      return this.accessor;
   }

   public SecretAuth setAccessor(String accessor) {
      this.accessor = accessor;
      return this;
   }

   public List getPolicies() {
      return this.policies;
   }

   public SecretAuth setPolicies(List policies) {
      this.policies = policies;
      return this;
   }

   public Map getMetadata() {
      return this.metadata;
   }

   public SecretAuth setMetadata(Map metadata) {
      this.metadata = metadata;
      return this;
   }

   public int getLeaseDuration() {
      return this.leaseDuration;
   }

   public SecretAuth setLeaseDuration(int leaseDuration) {
      this.leaseDuration = leaseDuration;
      return this;
   }

   public boolean isRenewable() {
      return this.renewable;
   }

   public SecretAuth setRenewable(boolean renewable) {
      this.renewable = renewable;
      return this;
   }
}
