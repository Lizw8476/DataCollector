package com.streamsets.pipeline.stage.origin.restservice;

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
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

@StageDef(
   version = 11,
   label = "REST Service",
   description = "Listens for requests on an HTTP endpoint and sends response back",
   icon = "api.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   sendsResponse = true,
   onlineHelpRefUrl = "index.html?contextID=task_upp_lgp_q2b",
   upgrader = RestServicePushSourceUpgrader.class,
   upgraderDef = "upgrader/RestServiceDPushSource.yaml",
   tags = {"Server", "REST", "Service"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"dataFormatConfig.verifyChecksum", "dataFormatConfig.avroSchemaSource"})
@GenerateResourceBundle
public class RestServiceDPushSource extends DPushSource {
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
      defaultValue = "JSON",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig;
   @ConfigDefBean(
      groups = {"HTTP_RESPONSE"}
   )
   public ResponseConfigBean responseConfig;

   public RestServiceDPushSource() {
      this.dataFormat = DataFormat.JSON;
      this.dataFormatConfig = new DataParserFormatConfig();
      this.responseConfig = new ResponseConfigBean();
   }

   protected PushSource createPushSource() {
      if (this.dataFormat == DataFormat.AVRO) {
         this.dataFormatConfig.avroSchemaSource = OriginAvroSchemaSource.SOURCE;
      }

      return new RestServicePushSource(this.httpConfigs, this.maxRequestSizeMB, this.dataFormat, this.dataFormatConfig, this.responseConfig);
   }
}
