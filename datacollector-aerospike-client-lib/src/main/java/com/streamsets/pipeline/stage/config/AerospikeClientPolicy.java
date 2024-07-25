package com.streamsets.pipeline.stage.config;

import com.aerospike.client.policy.ClientPolicy;
import com.streamsets.pipeline.api.ConfigDefBean;

public class AerospikeClientPolicy {
   @ConfigDefBean(
      groups = {"#0"}
   )
   public AerospikeClientWritePolicy writePolicy;

   public ClientPolicy getAerospikeClientPolicy() {
      ClientPolicy clientPolicy = new ClientPolicy();
      clientPolicy.batchWritePolicyDefault = this.writePolicy.getAerospikeBatchWritePolicy();
      clientPolicy.writePolicyDefault = this.writePolicy.getAerospikeWritePolicy();
      return clientPolicy;
   }
}
