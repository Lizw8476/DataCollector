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
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutActionValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutActionValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutFailureActionValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutFailureActionValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValuesChooser;
import java.util.List;

public class WebClientTimeoutActionConfigurationBean implements WebClientInitialization {
   @ConfigDef(
      defaultValue = "[\"Default\"]",
      description = "Timeout type for which an specific action is required. Use Others for default behavior.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "#0",
      label = "Timeout Type",
      required = true,
      type = Type.MODEL
   )
   @MultiValueChooserModel(TimeoutTypeValuesChooser.class)
   public List types;
   @ConfigDef(
      defaultValue = "${unit:toMilliseconds(5, second)}",
      description = "Maximum time to wait for the specified timeout type. Use -1 to wait forever.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      elDefs = {TimeEL.class, TimeUnitEL.class},
      group = "#0",
      label = "Timeout",
      max = 2147483647L,
      min = -1L,
      required = true,
      type = Type.NUMBER
   )
   public int timeout;
   @ConfigDef(
      defaultValue = "ConstantRetry",
      description = "Action to apply for the corresponding timeout type.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1020,
      group = "#0",
      label = "Timeout Action",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(TimeoutActionValuesChooser.class)
   public TimeoutActionValues action;
   @ConfigDef(
      defaultValue = "${unit:toMilliseconds(1, second)}",
      dependsOn = "action",
      description = "Timeout backoff interval.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1030,
      elDefs = {TimeEL.class, TimeUnitEL.class},
      group = "#0",
      label = "Timeout Backoff Interval (ms)",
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
      displayPosition = 1040,
      group = "#0",
      label = "Timeout Max Retries",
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
      displayPosition = 1050,
      group = "#0",
      label = "Timeout Failure Action",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(TimeoutFailureActionValuesChooser.class)
   public TimeoutFailureActionValues failure;

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      if (this.types.isEmpty()) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.timeoutActions), WebClientError.WEB_CLIENT_CONFIGURATION_0004, new Object[0]));
      }

      if (this.types.stream().distinct().count() != (long)this.types.size()) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.timeoutActions), WebClientError.WEB_CLIENT_CONFIGURATION_0005, new Object[0]));
      }

      return issues;
   }
}
