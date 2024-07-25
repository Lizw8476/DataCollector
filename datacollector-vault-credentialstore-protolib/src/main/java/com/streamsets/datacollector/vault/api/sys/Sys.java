package com.streamsets.datacollector.vault.api.sys;

import com.google.api.client.http.HttpTransport;
import com.streamsets.datacollector.vault.VaultConfiguration;
import com.streamsets.datacollector.vault.api.VaultException;

public class Sys {
   private final Lease lease;
   private final Auth auth;
   private final Mounts mounts;
   private final Policy policy;

   public Sys(VaultConfiguration conf, HttpTransport httpTransport) throws VaultException {
      this.lease = new Lease(conf, httpTransport);
      this.auth = new Auth(conf, httpTransport);
      this.mounts = new Mounts(conf, httpTransport);
      this.policy = new Policy(conf, httpTransport);
   }

   public Lease lease() {
      return this.lease;
   }

   public Auth auth() {
      return this.auth;
   }

   public Mounts mounts() {
      return this.mounts;
   }

   public Policy policy() {
      return this.policy;
   }
}
