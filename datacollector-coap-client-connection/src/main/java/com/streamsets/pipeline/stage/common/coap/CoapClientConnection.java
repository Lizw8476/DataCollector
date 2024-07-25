package com.streamsets.pipeline.stage.common.coap;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.lib.el.RecordEL;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "CoAP Client",
   type = "STREAMSETS_COAP_CLIENT",
   description = "Connects to CoAP Client",
   version = 1,
   upgraderDef = "upgrader/CoapClientConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(CoapClientConnectionGroups.class)
public class CoapClientConnection {
   public static final String TYPE = "STREAMSETS_COAP_CLIENT";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Resource URL",
      description = "The CoAP resource URL",
      displayPosition = 60,
      defaultValue = "coap://localhost:5683/sdc",
      evaluation = Evaluation.EXPLICIT,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class},
      group = "#0"
   )
   public String resourceUrl = "";
}
