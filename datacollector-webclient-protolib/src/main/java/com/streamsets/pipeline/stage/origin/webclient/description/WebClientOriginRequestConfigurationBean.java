package com.streamsets.pipeline.stage.origin.webclient.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientRequestConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.domain.GroupingStyleValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpCollectModeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpIngestionModeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpIngestionModeValuesChooser;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class WebClientOriginRequestConfigurationBean extends WebClientRequestConfigurationBean {
   @ConfigDef(
      defaultValue = "Polling",
      description = "Defines how to gather data from the endpoint.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Request",
      label = "Ingestion Mode",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(HttpIngestionModeValuesChooser.class)
   public HttpIngestionModeValues ingestionMode;
   @ConfigDef(
      defaultValue = "${unit:convert(5, second, millisecond)}",
      dependsOn = "ingestionMode",
      description = "Determines how often a poll occurs to check for new data.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      elDefs = {TimeEL.class, TimeUnitEL.class},
      group = "Request",
      label = "Polling Interval (ms)",
      required = true,
      triggeredByValue = {"Polling"},
      type = Type.NUMBER
   )
   public long pollingInterval;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "method",
      description = "Expression used to determine the HTTP method to apply.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2000,
      group = "Request",
      label = "Method Expression",
      required = true,
      type = Type.STRING,
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"Expression"}
   )
   public String methodExpression;
   @ConfigDef(
      defaultValue = "[]",
      description = "Additional common headers to include in the request.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 2010,
      group = "Request",
      label = "Common Headers",
      required = false,
      type = Type.MODEL
   )
   @ListBeanModel
   public List commonHeaders;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "method",
      description = "Data to include as the request body.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 4000,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {TimeEL.class, TimeNowEL.class, TimeUnitEL.class},
      group = "Request",
      label = "Request Body",
      lines = 2,
      required = false,
      type = Type.TEXT,
      triggeredByValue = {"Delete", "Post", "Put", "Patch", "Expression"}
   )
   public String requestBody = "";

   public GroupingStyleValues groupingStyle() {
      throw new UnsupportedOperationException();
   }

   public String methodExpression() {
      return this.methodExpression;
   }

   public HttpIngestionModeValues ingestionMode() {
      return this.ingestionMode;
   }

   public List commonHeaders() {
      return this.commonHeaders;
   }

   public String requestBody() {
      return this.requestBody;
   }

   public int requestThreads() {
      return 1;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      super.init(context, configuration, issues);
      if (this.ingestionMode == HttpIngestionModeValues.Streaming && configuration.responseData().collectMode() != HttpCollectModeValues.Stream) {
         issues.add(context.createConfigIssue(WebClientGroup.Request.getLabel(), configuration.rootSetting(WebClientSetting.ingestionMode), WebClientError.WEB_CLIENT_CONFIGURATION_0000, new Object[0]));
      }

      AtomicInteger index = new AtomicInteger();
      index.set(0);
      this.commonHeaders.forEach((commonHeader) -> {
         commonHeader.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      return issues;
   }
}
