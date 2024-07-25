package com.streamsets.pipeline.stage.config;

import com.aerospike.client.policy.ClientPolicy;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.aerospikeclient.AerospikeClientConnection;

public class AerospikeClientConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AEROSPIKE",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)},
      groups = {"AEROSPIKE"}
   )
   public AerospikeClientConnection aerospikeClientConnection;
   @ConfigDefBean(
      groups = {"AEROSPIKE"}
   )
   public AerospikeClientPolicy aerospikeClientPolicy;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Namespace",
      description = "Aerospike namespace",
      displayPosition = 10,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      group = "DATA"
   )
   public String namespace;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Set",
      description = "Aerospike namespace set",
      displayPosition = 20,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      group = "DATA"
   )
   public String set;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Key",
      description = "Aerospike record key",
      displayPosition = 30,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      group = "DATA"
   )
   public String key;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Merge Map Bins",
      description = "Select to merge a bin of type Map with a new Map bin",
      displayPosition = 40,
      group = "DATA",
      displayMode = DisplayMode.ADVANCED
   )
   public boolean mergeMapBins = true;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Append List Bins",
      description = "Select to append a bin of type List with the elements in a new List bin",
      displayPosition = 50,
      group = "DATA",
      displayMode = DisplayMode.ADVANCED
   )
   public boolean appendListBins = true;

   public ClientPolicy getClientPolicy() {
      ClientPolicy clientPolicy = this.aerospikeClientPolicy.getAerospikeClientPolicy();
      this.aerospikeClientConnection.configureClientPolicyAuth(clientPolicy);
      return clientPolicy;
   }
}
