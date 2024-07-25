package com.streamsets.pipeline.stage.origin.httpserver.nifi;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.httpsource.RawHttpConfigs;
import com.streamsets.pipeline.stage.origin.httpserver.Groups;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import com.streamsets.pipeline.stage.origin.lib.FlowFileDataFormatChooserValues;
import com.streamsets.pipeline.stage.origin.lib.FlowFileVersion;
import com.streamsets.pipeline.stage.origin.lib.FlowFileVersionsChooserValues;
import com.streamsets.pipeline.stage.origin.lib.OuterDataParserFormatConfig;

/** @deprecated */
@StageDef(
   version = 5,
   label = "NiFi HTTP Server",
   description = "Listens for requests from a NiFi HTTP endpoint",
   icon = "Apache-nifi-logo.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   beta = true,
   upgraderDef = "upgrader/NiFiHttpServerDPushSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_zyq_mqr_xhb",
   tags = {"HTTP", "NiFi", "Client"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"httpConfigs.tlsConfigBean.useRemoteTrustStore", "httpConfigs.tlsConfigBean.trustStoreFilePath", "httpConfigs.tlsConfigBean.trustedCertificates", "httpConfigs.tlsConfigBean.trustStoreType", "httpConfigs.tlsConfigBean.trustStorePassword", "httpConfigs.tlsConfigBean.trustStoreAlgorithm", "httpConfigs.needClientAuth", "httpConfigs.useApiGateway", "httpConfigs.serviceName", "httpConfigs.needGatewayAuth"})
@Deprecated
@GenerateResourceBundle
public class NiFiHttpServerDPushSource extends DPushSource {
   @ConfigDefBean
   public RawHttpConfigs httpConfigs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Request Size (MB)",
      defaultValue = "100",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      min = 1L,
      max = 2147483647L
   )
   public int maxRequestSizeMB;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "FlowFile Version",
      description = "Version of FlowFile",
      defaultValue = "FLOWFILE_V3",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(FlowFileVersionsChooserValues.class)
   public FlowFileVersion flowFileVersion;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(FlowFileDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig;

   public NiFiHttpServerDPushSource() {
      this.flowFileVersion = FlowFileVersion.FLOWFILE_V3;
   }

   protected PushSource createPushSource() {
      OuterDataParserFormatConfig outerConfig = new OuterDataParserFormatConfig(DataFormat.FLOWFILE, this.dataFormat, this.dataFormatConfig, new Object[]{this.flowFileVersion});
      return new HttpServerPushSourceNiFi(this.httpConfigs, this.maxRequestSizeMB, DataFormat.FLOWFILE, outerConfig);
   }
}
