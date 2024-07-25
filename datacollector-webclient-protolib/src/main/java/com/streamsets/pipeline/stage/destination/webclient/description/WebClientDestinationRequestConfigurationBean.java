package com.streamsets.pipeline.stage.destination.webclient.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientRequestConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.domain.GroupingStyleValues;
import com.streamsets.pipeline.stage.webclient.common.domain.GroupingStyleValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpIngestionModeValues;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class WebClientDestinationRequestConfigurationBean extends WebClientRequestConfigurationBean {
   @ConfigDef(
      defaultValue = "Record",
      description = "Defines how to group records in a batch to generate requests.",
      displayMode = DisplayMode.BASIC,
      displayPosition = -1010,
      group = "Request",
      label = "Grouping Style",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(GroupingStyleValuesChooser.class)
   public GroupingStyleValues groupingStyle;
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
      elDefs = {RecordEL.class},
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
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      group = "Request",
      label = "Request Body",
      lines = 2,
      required = false,
      type = Type.TEXT,
      triggeredByValue = {"Delete", "Post", "Put", "Patch", "Expression"}
   )
   public String requestBody = "";
   @ConfigDef(
      defaultValue = "-2",
      description = "Maximum number of requests to make in simultaneously. Use negative values to indicate number of available cores multiplied by the absolute value of this setting.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 6000,
      group = "Request",
      label = "Maximum Parallel Requests",
      max = 2147483647L,
      min = -2147483648L,
      required = true,
      type = Type.NUMBER
   )
   public int requestThreads;

   public GroupingStyleValues groupingStyle() {
      return this.groupingStyle;
   }

   public String methodExpression() {
      return this.methodExpression;
   }

   public HttpIngestionModeValues ingestionMode() {
      return null;
   }

   public List commonHeaders() {
      return this.commonHeaders;
   }

   public String requestBody() {
      return this.requestBody;
   }

   public int requestThreads() {
      return this.requestThreads;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      super.init(context, configuration, issues);
      AtomicInteger index = new AtomicInteger();
      index.set(0);
      this.commonHeaders.forEach((commonHeader) -> {
         commonHeader.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      return issues;
   }
}
