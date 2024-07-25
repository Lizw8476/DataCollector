package com.streamsets.pipeline.stage.origin.httpserver;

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
import com.streamsets.pipeline.config.OriginAvroSchemaSource;
import com.streamsets.pipeline.lib.http.DataFormatChooserValues;
import com.streamsets.pipeline.lib.httpsource.HttpSourceConfigs;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

@StageDef(
   version = 17,
   label = "HTTP Server",
   description = "Listens for requests on an HTTP endpoint",
   icon = "httpserver_multithreaded.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_pgw_b3b_4y",
   upgrader = HttpServerPushSourceUpgrader.class,
   upgraderDef = "upgrader/HttpServerDPushSource.yaml",
   tags = {"HTTP", "HTTPS", "API", "REST", "Server"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"dataFormatConfig.verifyChecksum", "dataFormatConfig.avroSchemaSource", "httpConfigs.tlsConfigBean.useRemoteTrustStore", "httpConfigs.tlsConfigBean.trustStoreFilePath", "httpConfigs.tlsConfigBean.trustedCertificates", "httpConfigs.tlsConfigBean.trustStoreType", "httpConfigs.tlsConfigBean.trustStorePassword", "httpConfigs.tlsConfigBean.trustStoreAlgorithm", "httpConfigs.needClientAuth", "httpConfigs.useApiGateway", "httpConfigs.serviceName", "httpConfigs.needGatewayAuth"})
@GenerateResourceBundle
public class HttpServerDPushSource extends DPushSource {
   @ConfigDefBean
   public HttpSourceConfigs httpConfigs;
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
      label = "Data Format",
      description = "HTTP payload data format",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();

   protected PushSource createPushSource() {
      if (this.dataFormat == DataFormat.AVRO) {
         this.dataFormatConfig.avroSchemaSource = OriginAvroSchemaSource.SOURCE;
      }

      return new HttpServerPushSource(this.httpConfigs, this.maxRequestSizeMB, this.dataFormat, this.dataFormatConfig);
   }
}
