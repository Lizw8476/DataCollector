package com.streamsets.datacollector.vault;

import com.google.api.client.util.Key;
import java.util.List;
import java.util.Map;

public class Secret {
   @Key("lease_id")
   private String leaseId;
   @Key
   private boolean renewable;
   @Key("lease_duration")
   private int leaseDuration;
   @Key
   private Map data;
   @Key
   private SecretAuth auth;
   @Key
   private List errors;

   public String getLeaseId() {
      return this.leaseId;
   }

   public boolean isRenewable() {
      return this.renewable;
   }

   public int getLeaseDuration() {
      return this.leaseDuration;
   }

   public Map getData() {
      return this.data;
   }

   public SecretAuth getAuth() {
      return this.auth;
   }

   public List getErrors() {
      return this.errors;
   }

   public Secret setLeaseId(String leaseId) {
      this.leaseId = leaseId;
      return this;
   }

   public Secret setRenewable(boolean renewable) {
      this.renewable = renewable;
      return this;
   }

   public Secret setLeaseDuration(int leaseDuration) {
      this.leaseDuration = leaseDuration;
      return this;
   }

   public Secret setData(Map data) {
      this.data = data;
      return this;
   }

   public Secret setAuth(SecretAuth auth) {
      this.auth = auth;
      return this;
   }

   public Secret setErrors(List errors) {
      this.errors = errors;
      return this;
   }
}
