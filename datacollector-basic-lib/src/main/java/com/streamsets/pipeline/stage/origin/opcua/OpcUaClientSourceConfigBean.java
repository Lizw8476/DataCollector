package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.opcuaclient.connection.OpcUaClientConnection;
import java.util.List;

public class OpcUaClientSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_OPC_UA_CLIENT",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"OPC_UA", "SECURITY"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public OpcUaClientConnection connection;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Application Name",
      defaultValue = "SDC OPC UA Client",
      description = "Specify the OPC UA client application name",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "OPC_UA"
   )
   public String applicationName = "SDC OPC UA Client";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Application URI",
      defaultValue = "urn:sdc:pipeline:${pipeline:id()}",
      description = "Specify the OPC UA resource URL",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "OPC_UA",
      dependsOn = "connection.tlsConfig.tlsEnabled",
      triggeredByValue = {"false"}
   )
   public String applicationUri = "urn:sdc:pipeline:${pipeline:id()}";
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Request Timeout",
      defaultValue = "5000",
      description = "OPC UA request timeout in milliseconds.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "OPC_UA"
   )
   public int requestTimeoutMillis = 5000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Session Timeout",
      defaultValue = "120000",
      description = "OPC UA session timeout in milliseconds.",
      displayPosition = 45,
      displayMode = DisplayMode.ADVANCED,
      group = "OPC_UA"
   )
   public int sessionTimeoutMillis = 120000;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Processing Mode",
      defaultValue = "POLLING",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "OPC_UA"
   )
   @ValueChooserModel(OpcUaReadModeChooserValues.class)
   public OpcUaReadMode readMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Polling Interval (ms)",
      defaultValue = "5000",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "OPC_UA",
      dependsOn = "readMode",
      triggeredByValue = {"POLLING"}
   )
   public long pollingInterval;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "NodeId Fetch Mode",
      defaultValue = "MANUAL",
      displayPosition = 200,
      displayMode = DisplayMode.BASIC,
      group = "NODE_IDS"
   )
   @ValueChooserModel(NodeIdFetchModeChooserValues.class)
   public NodeIdFetchMode nodeIdFetchMode;
   @ConfigDef(
      label = "",
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      description = "Fields to generate of the indicated Node Id",
      displayPosition = 210,
      displayMode = DisplayMode.BASIC,
      group = "NODE_IDS",
      dependsOn = "nodeIdFetchMode",
      triggeredByValue = {"MANUAL"}
   )
   @ListBeanModel
   public List nodeIdConfigs;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "NodeId File Path",
      defaultValue = "${runtime:loadResource('', false)}",
      description = "File path to the NodeId file. Or an expression that points to the correct runtime resource file.",
      displayPosition = 220,
      displayMode = DisplayMode.BASIC,
      group = "NODE_IDS",
      dependsOn = "nodeIdFetchMode",
      triggeredByValue = {"FILE"}
   )
   public String nodeIdConfigsFilePath;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Root Node Identifier",
      defaultValue = "",
      description = "The identifier for a root node in the address space of an OPC UA server",
      displayPosition = 220,
      displayMode = DisplayMode.BASIC,
      group = "NODE_IDS",
      dependsOn = "nodeIdFetchMode",
      triggeredByValue = {"BROWSE"}
   )
   public String rootIdentifier;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Root Node Identifier Type",
      description = "The format and data type of the identifier",
      defaultValue = "NUMERIC",
      displayPosition = 230,
      displayMode = DisplayMode.BASIC,
      group = "NODE_IDS",
      dependsOn = "nodeIdFetchMode",
      triggeredByValue = {"BROWSE"}
   )
   @ValueChooserModel(IdentifierTypeChooserValues.class)
   public IdentifierType rootIdentifierType;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Root Node Namespace Index",
      description = "The index an OPC UA server uses for a namespace URI",
      min = 0L,
      displayPosition = 240,
      displayMode = DisplayMode.BASIC,
      group = "NODE_IDS",
      dependsOn = "nodeIdFetchMode",
      triggeredByValue = {"BROWSE"}
   )
   public int rootNamespaceIndex;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "NodeId Refresh Interval (sec)",
      description = "Refresh interval for updating Node IDs by browsing root Node ID.",
      defaultValue = "3600",
      displayPosition = 240,
      displayMode = DisplayMode.ADVANCED,
      group = "NODE_IDS",
      dependsOn = "nodeIdFetchMode",
      triggeredByValue = {"BROWSE"}
   )
   public long refreshNodeIdsInterval;
   @ConfigDefBean
   public OpcUaClientSourceEncodingLimitsBean encodingLimitsConf;

   public OpcUaClientSourceConfigBean() {
      this.readMode = OpcUaReadMode.POLLING;
      this.pollingInterval = 5000L;
      this.nodeIdFetchMode = NodeIdFetchMode.MANUAL;
      this.rootIdentifier = "";
      this.rootIdentifierType = IdentifierType.NUMERIC;
      this.rootNamespaceIndex = 0;
      this.refreshNodeIdsInterval = 3600L;
   }

   protected OpcUaClientConnection getConnection() {
      return this.connection;
   }
}
