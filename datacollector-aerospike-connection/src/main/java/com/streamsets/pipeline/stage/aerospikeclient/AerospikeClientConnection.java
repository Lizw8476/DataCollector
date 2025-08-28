package com.streamsets.pipeline.stage.aerospikeclient;

import com.aerospike.client.Host;
import com.aerospike.client.policy.AuthMode;
import com.aerospike.client.policy.ClientPolicy;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.ArrayList;
import java.util.List;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Aerospike",
   type = "STREAMSETS_AEROSPIKE",
   description = "Connects to Aerospike",
   version = 1,
   upgraderDef = "",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(AerospikeConnectionGroups.class)
public class AerospikeClientConnection {
   public static final String TYPE = "STREAMSETS_AEROSPIKE";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Nodes",
      description = "Aerospike nodes",
      displayPosition = 0,
      group = "#0"
   )
   @ListBeanModel
   public List aerospikeNodes = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Authentication",
      description = "Select to authenticate with Aerospike",
      displayPosition = 10,
      group = "#0"
   )
   public boolean useAuthentication = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "INTERNAL",
      label = "Authentication mode",
      description = "Authentication mode to use to connect to Aerospike",
      dependsOn = "useAuthentication",
      triggeredByValue = {"true"},
      displayPosition = 20,
      group = "#0"
   )
   @ValueChooserModel(AerospikeAuthModeTypeChooserValues.class)
   public AerospikeAuthMode authMode;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "User",
      description = "Aerospike user",
      displayPosition = 30,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useAuthentication",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authMode",
   triggeredByValues = {"EXTERNAL", "EXTERNAL_INSECURE", "INTERNAL"}
)}
   )
   public CredentialValue user;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Aerospike password",
      displayPosition = 40,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useAuthentication",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authMode",
   triggeredByValues = {"EXTERNAL", "EXTERNAL_INSECURE", "INTERNAL"}
)}
   )
   public CredentialValue password;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use TLS",
      description = "Select to connect to Aerospike with TLS",
      displayPosition = 50,
      group = "#0"
   )
   public boolean useTls;
   @ConfigDefBean(
      groups = {"#0"},
      dependencies = {@Dependency(
   configName = "useTls",
   triggeredByValues = {"true"}
)}
   )
   private AerospikeTLSConfig aerospikeTLSConfig;

   public AerospikeClientConnection() {
      this.authMode = AerospikeAuthMode.INTERNAL;
      this.useTls = false;
      this.aerospikeTLSConfig = new AerospikeTLSConfig();
   }

   public Host[] getAerospikeHosts() {
      //return (Host[])this.aerospikeNodes.stream().map(AerospikeNodes::getAerospikeHost).toArray((x$0) -> {
      return (Host[]) this.aerospikeNodes.stream().map(s -> new AerospikeNodes().getAerospikeHost()).toArray((x$0) -> {
         return new Host[x$0];
      });
   }

   public void configureClientPolicyAuth(ClientPolicy clientPolicy) {
      if (this.useAuthentication) {
         clientPolicy.authMode = AuthMode.valueOf(this.authMode.name());
         clientPolicy.user = this.user.get();
         clientPolicy.password = this.password.get();
      }

      if (this.useTls) {
         clientPolicy.tlsPolicy = this.aerospikeTLSConfig.getTlsPolicy();
      }

   }
}
