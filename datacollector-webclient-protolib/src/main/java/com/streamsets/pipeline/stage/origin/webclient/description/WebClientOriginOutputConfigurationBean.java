package com.streamsets.pipeline.stage.origin.webclient.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientOutputConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public class WebClientOriginOutputConfigurationBean extends WebClientOutputConfigurationBean {
   @ConfigDef(
      defaultValue = "20000",
      displayMode = DisplayMode.ADVANCED,
      description = "Maximum number of records in a batch.",
      displayPosition = 1000,
      group = "Output",
      label = "Max Batch Size (records)",
      max = 2147483647L,
      min = 1L,
      required = true,
      type = Type.NUMBER
   )
   public int maxBatchSize;
   @ConfigDef(
      defaultValue = "${unit:toMilliseconds(30, second)}",
      displayMode = DisplayMode.ADVANCED,
      description = "Maximum time to wait to fill a batch before sending it. If it's set to -1, it will wait until the batch is full (based on the Max Batch Size configuration). Multiply by 1000 if using ELs (eg.: ${1 * MINUTES * 1000}).",
      displayPosition = 1010,
      elDefs = {TimeEL.class, TimeUnitEL.class},
      group = "Output",
      label = "Batch Wait Time (ms)",
      required = true,
      type = Type.NUMBER,
      max = 2147483647L,
      min = -1L
   )
   public int maxBatchWaitTime;

   public int maxBatchSize() {
      return this.maxBatchSize;
   }

   public int maxBatchWaitTime() {
      return this.maxBatchWaitTime;
   }

   public String outputField() {
      throw new UnsupportedOperationException("This stage has no output field.");
   }

   public MultipleValuesBehavior multipleValuesBehavior() {
      return MultipleValuesBehavior.SPLIT_INTO_MULTIPLE_RECORDS;
   }

   public MissingValuesBehavior missingValuesBehavior() {
      throw new UnsupportedOperationException("This stage has no 'Missing Values Behavior' option.");
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      if (this.maxBatchWaitTime == 0) {
         issues.add(context.createConfigIssue(WebClientGroup.Output.getLabel(), configuration.rootSetting(WebClientSetting.maxBatchWaitTime), WebClientError.WEB_CLIENT_CONFIGURATION_0001, new Object[0]));
      }

      return issues;
   }
}
