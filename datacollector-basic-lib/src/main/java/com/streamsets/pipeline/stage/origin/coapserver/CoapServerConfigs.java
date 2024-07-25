package com.streamsets.pipeline.stage.origin.coapserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.Collections;
import java.util.Map;

public class CoapServerConfigs {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5683",
      label = "CoAP Listening Port",
      description = "CoAP endpoint to listen for data.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "COAP",
      min = 1L,
      max = 65535L
   )
   public int port;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Max Concurrent Requests",
      description = "Maximum number of concurrent requests allowed by the origin.",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED,
      group = "COAP",
      min = 1L,
      max = 200L
   )
   public int maxConcurrentRequests;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "sdc",
      label = "Resource Name",
      description = "CoAP Resource Name",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "COAP"
   )
   public CredentialValue resourceName;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Network Configuration",
      description = "Additional network configuration properties. Values here override default values.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "COAP"
   )
   public Map networkConfigs = Collections.emptyMap();
}
