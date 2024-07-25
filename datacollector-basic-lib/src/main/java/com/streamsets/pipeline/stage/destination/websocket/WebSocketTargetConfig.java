package com.streamsets.pipeline.stage.destination.websocket;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.stage.destination.http.DataFormatChooserValues;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.util.Collections;
import java.util.List;

public class WebSocketTargetConfig {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data Format of the response.",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Resource URL",
      defaultValue = "ws://localhost:8080",
      description = "The WebSocket resource URL",
      elDefs = {RecordEL.class},
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   public String resourceUrl;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Headers",
      description = "Headers to include in the request",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "WEB_SOCKET"
   )
   @ListBeanModel
   public List headers;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Request Time (sec)",
      defaultValue = "60",
      description = "Maximum time to wait for each request completion.",
      displayPosition = 999,
      displayMode = DisplayMode.ADVANCED,
      group = "WEB_SOCKET"
   )
   public long maxRequestCompletionSecs;
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfig;

   public WebSocketTargetConfig() {
      this.dataFormat = DataFormat.JSON;
      this.resourceUrl = "";
      this.headers = Collections.emptyList();
      this.maxRequestCompletionSecs = 60L;
      this.tlsConfig = new TlsConfigBean();
   }
}
