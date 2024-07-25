package com.streamsets.datacollector.vault.api.sys;

import com.google.api.client.http.HttpTransport;
import com.streamsets.datacollector.vault.Secret;
import com.streamsets.datacollector.vault.VaultConfiguration;
import com.streamsets.datacollector.vault.api.VaultEndpoint;
import com.streamsets.datacollector.vault.api.VaultException;

public class Lease extends VaultEndpoint {
   public Lease(VaultConfiguration conf, HttpTransport transport) throws VaultException {
      super(conf, transport);
   }

   public Secret renew(String leaseId) throws VaultException {
      return this.getSecret("/v1/sys/renew/" + leaseId, "PUT");
   }
}
