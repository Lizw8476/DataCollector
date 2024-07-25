package com.streamsets.pipeline.stage.processor.webclient.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MissingValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientOutputConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public class WebClientProcessorOutputConfigurationBean extends WebClientOutputConfigurationBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Output Field",
      description = "Field in which to place the result of the HTTP request.",
      displayPosition = 1000,
      displayMode = DisplayMode.BASIC,
      group = "Output"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String outputField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values.",
      defaultValue = "FIRST_ONLY",
      displayPosition = 1010,
      displayMode = DisplayMode.BASIC,
      group = "Output"
   )
   @ValueChooserModel(MultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Missing Values Behavior",
      description = "How to handle missing values.",
      defaultValue = "PASS_RECORD_ON",
      displayPosition = 1020,
      displayMode = DisplayMode.BASIC,
      group = "Output"
   )
   @ValueChooserModel(MissingValuesBehaviorChooserValues.class)
   public MissingValuesBehavior missingValuesBehavior;

   public WebClientProcessorOutputConfigurationBean() {
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
      this.missingValuesBehavior = MissingValuesBehavior.DEFAULT;
   }

   public int maxBatchSize() {
      return 0;
   }

   public int maxBatchWaitTime() {
      return 0;
   }

   public String outputField() {
      return this.outputField;
   }

   public MultipleValuesBehavior multipleValuesBehavior() {
      return this.multipleValuesBehavior;
   }

   public MissingValuesBehavior missingValuesBehavior() {
      return this.missingValuesBehavior;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }
}
