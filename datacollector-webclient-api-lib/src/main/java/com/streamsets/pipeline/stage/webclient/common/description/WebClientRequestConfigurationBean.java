package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientRequestConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpRequestMethodValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpRequestMethodValuesChooser;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class WebClientRequestConfigurationBean implements WebClientInitialization, WebClientRequestConfiguration {
   @ConfigDef(
      defaultValue = "Get",
      description = "HTTP Method to apply in the requested resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1020,
      group = "Request",
      label = "Method",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(HttpRequestMethodValuesChooser.class)
   public HttpRequestMethodValues method;
   @ConfigDef(
      defaultValue = "[]",
      description = "Additional security headers to include in the request.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 3000,
      group = "Request",
      label = "Security Headers",
      required = false,
      type = Type.MODEL
   )
   @ListBeanModel
   public List securityHeaders;
   @ConfigDef(
      defaultValue = "application/json",
      dependsOn = "method",
      description = "Request content type to set if not specified as a header.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 4010,
      group = "Request",
      label = "Default Request Content Type",
      required = false,
      triggeredByValue = {"Delete", "Post", "Put"},
      type = Type.STRING
   )
   public String defaultRequestContentType;
   @ConfigDef(
      defaultValue = "UTC",
      description = "Time zone to use in time expressions.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 4020,
      group = "Request",
      label = "Request Time Zone",
      required = false,
      type = Type.MODEL
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String requestTimeZone;
   @ConfigDef(
      defaultValue = "${unit:milliseconds(1)}",
      description = "Time to wait between consecutive requests.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 5000,
      elDefs = {TimeEL.class, TimeUnitEL.class},
      group = "Request",
      label = "Wait Time between Requests (ms)",
      max = 2147483647L,
      min = -1L,
      required = true,
      type = Type.NUMBER
   )
   public int requestWaitTime;

   public HttpRequestMethodValues method() {
      return this.method;
   }

   public List securityHeaders() {
      return this.securityHeaders;
   }

   public String defaultRequestContentType() {
      return this.defaultRequestContentType;
   }

   public String requestTimeZone() {
      return this.requestTimeZone;
   }

   public int requestWaitTime() {
      return this.requestWaitTime;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      AtomicInteger index = new AtomicInteger();
      index.set(0);
      this.securityHeaders.forEach((securityHeader) -> {
         securityHeader.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      return issues;
   }
}
