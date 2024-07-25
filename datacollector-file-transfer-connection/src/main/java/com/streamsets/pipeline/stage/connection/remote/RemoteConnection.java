package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "SFTP/FTP/FTPS",
   type = "STREAMSETS_REMOTE_FILE",
   description = "SFTP/FTP/FTPS connector",
   version = 2,
   upgraderDef = "upgrader/RemoteConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(RemoteConnectionGroups.class)
public class RemoteConnection {
   public static final String TYPE = "STREAMSETS_REMOTE_FILE";
   @ConfigDefBean(
      groups = {"#1"}
   )
   public CredentialsConfig credentials = new CredentialsConfig();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "sftp://host:port",
      label = "Resource URL",
      description = "Specify the SFTP/FTP/FTPS URL",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String remoteAddress;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "SFTP",
      label = "Protocol",
      description = "Protocol to connect to the server.",
      displayPosition = 15,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(ProtocolChooserValues.class)
   public Protocol protocol;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable Proxy",
      description = "Enable connecting through a proxy",
      displayPosition = 16,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public Boolean enableProxy;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "HTTP",
      label = "Proxy Type",
      description = "Specify the proxy type used",
      displayPosition = 17,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "enableProxy",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(ProxyTypeChooserValues.class)
   public ProxyType proxyType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Proxy URL",
      description = "Specify the proxy URL where the SFTP/FTP/FTPS server is located (ex: http://host:port)",
      displayPosition = 18,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "enableProxy",
      triggeredByValue = {"true"}
   )
   public String proxyAddress;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "EXPLICIT",
      label = "FTPS Mode",
      description = "FTP encryption negotiation mode. \"Implicit\" mode assumes that encryption will be used immediately. \"Explicit\" mode (also called FTPES) means that plain FTP will be used to connect and then encryption will be negotiated.",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "protocol",
      triggeredByValue = {"FTPS"}
   )
   @ValueChooserModel(FTPSModeChooserValues.class)
   public FTPSMode ftpsMode;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "PRIVATE",
      label = "FTPS Data Channel Protection Level",
      description = "Sets the FTPS data channel protection level to either \"Clear\" (equivalent of \"PROT C\") or \"Private\" (equivalent of \"PROT P\").  \"Private\" means that the communication and data are both encrypted, while \"Clear\" means that only the communication is encrypted.",
      displayPosition = 65,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "protocol",
      triggeredByValue = {"FTPS"}
   )
   @ValueChooserModel(FTPSDataChannelProtectionLevelChooserValues.class)
   public FTPSDataChannelProtectionLevel ftpsDataChannelProtectionLevel;

   public RemoteConnection() {
      this.protocol = Protocol.SFTP;
      this.enableProxy = false;
      this.ftpsMode = FTPSMode.EXPLICIT;
      this.ftpsDataChannelProtectionLevel = FTPSDataChannelProtectionLevel.PRIVATE;
   }
}
