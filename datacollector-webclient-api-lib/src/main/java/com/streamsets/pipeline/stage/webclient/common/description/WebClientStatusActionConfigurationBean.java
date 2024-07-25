package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.StatusActionValues;
import com.streamsets.pipeline.stage.webclient.common.domain.StatusActionValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.StatusFailureActionValues;
import com.streamsets.pipeline.stage.webclient.common.domain.StatusFailureActionValuesChooser;
import java.util.List;

public class WebClientStatusActionConfigurationBean implements WebClientInitialization {
   @ConfigDef(
      defaultValue = "[\"Default\"]",
      description = "HTTP status codes for which an specific action is required. Use 0 for default behavior.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "#0",
      label = "Status Code",
      required = true,
      type = Type.MODEL
   )
   @MultiValueChooserModel(HttpStatusValuesChooser.class)
   public List codes;
   @ConfigDef(
      defaultValue = "ConstantRetry",
      description = "Action to apply for the corresponding HTTP status.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      group = "#0",
      label = "Status Action",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(StatusActionValuesChooser.class)
   public StatusActionValues action;
   @ConfigDef(
      defaultValue = "${unit:toMilliseconds(1, second)}",
      dependsOn = "action",
      description = "Status backoff interval.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1020,
      elDefs = {TimeEL.class, TimeUnitEL.class},
      group = "#0",
      label = "Status Backoff Interval (ms)",
      min = 1L,
      max = Long.MAX_VALUE,
      required = true,
      triggeredByValue = {"ConstantRetry", "LinearRetry", "ExponentialRetry"},
      type = Type.NUMBER
   )
   public long backoff;
   @ConfigDef(
      defaultValue = "5",
      dependsOn = "action",
      description = "Maximum number of times to retry. Use -1 to retry forever.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1030,
      group = "#0",
      label = "Status Max Retries",
      max = 2147483647L,
      min = -1L,
      required = true,
      triggeredByValue = {"ConstantRetry", "LinearRetry", "ExponentialRetry"},
      type = Type.NUMBER
   )
   public long retries;
   @ConfigDef(
      defaultValue = "Error",
      description = "Action to apply when number of retries exhausted.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1040,
      group = "#0",
      label = "Status Failure Action",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(StatusFailureActionValuesChooser.class)
   public StatusFailureActionValues failure;

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      if (this.codes.isEmpty()) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.statusActions), WebClientError.WEB_CLIENT_CONFIGURATION_0002, new Object[0]));
      }

      if (this.codes.stream().distinct().count() != (long)this.codes.size()) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.statusActions), WebClientError.WEB_CLIENT_CONFIGURATION_0003, new Object[0]));
      }

      return issues;
   }
}
