package com.streamsets.pipeline.stage.origin.coapserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.coap.Groups;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

@StageDef(
   version = 4,
   label = "CoAP Server",
   description = "Listens for requests on a CoAP endpoint",
   icon = "coap_multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   upgraderDef = "upgrader/CoapServerDPushSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_hsb_l3n_sz",
   tags = {"CoAP", "Server"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"dataFormatConfig.verifyChecksum", "dataFormatConfig.avroSchemaSource"})
@GenerateResourceBundle
public class CoapServerDPushSource extends DPushSource {
   @ConfigDefBean(
      groups = {"COAP"}
   )
   public CoapServerConfigs coAPServerConfigs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "HTTP payload data format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();

   protected PushSource createPushSource() {
      return new CoapServerPushSource(this.coAPServerConfigs, this.dataFormat, this.dataFormatConfig);
   }
}
