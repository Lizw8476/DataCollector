package com.streamsets.pipeline.stage.aerospikeclient;

import com.aerospike.client.Host;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class AerospikeNodes {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Address",
      description = "Address to Aerospike node",
      displayPosition = 10,
      group = "#0"
   )
   public String address;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Port",
      description = "Port to Aerospike node",
      displayPosition = 20,
      group = "#0"
   )
   public int port;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Cluster TLS Name",
      description = "",
      displayPosition = 30,
      group = "#0"
   )
   public String clusterTlsName = "";

   Host getAerospikeHost() {
      return this.clusterTlsName.isEmpty() ? new Host(this.address, this.port) : new Host(this.address, this.clusterTlsName, this.port);
   }
}
