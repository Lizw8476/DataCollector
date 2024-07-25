package com.streamsets.pipeline.stage.destination.coap;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.common.coap.CoapClientConfigBean;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class CoapClientTargetConfig extends CoapClientConfigBean {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data Format of the response. Response will be parsed before being placed in the record.",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(com.streamsets.pipeline.stage.destination.http.DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "CoAP Method",
      defaultValue = "POST",
      description = "CoAP method to send",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "COAP"
   )
   @ValueChooserModel(CoapMethodChooserValues.class)
   public HttpMethod coapMethod;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Request Type",
      defaultValue = "NONCONFIRMABLE",
      description = "Specify the type of requests.",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "COAP"
   )
   @ValueChooserModel(RequestTypeChooserValues.class)
   public RequestType requestType;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Connect Timeout",
      defaultValue = "2000",
      description = "CoAP connection timeout in milliseconds. 0 means no timeout.",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "COAP"
   )
   public int connectTimeoutMillis;

   public CoapClientTargetConfig() {
      this.dataFormat = DataFormat.JSON;
      this.coapMethod = HttpMethod.POST;
      this.requestType = RequestType.NONCONFIRMABLE;
      this.connectTimeoutMillis = 2000;
   }
}
