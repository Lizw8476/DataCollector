package com.streamsets.pipeline.stage.destination.webclient.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientCommonHeaderConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import java.util.List;

public class WebClientDestinationCommonHeaderConfigurationBean implements WebClientInitialization, WebClientCommonHeaderConfiguration {
   @ConfigDef(
      defaultValue = "",
      description = "Name of header.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Request",
      label = "Name",
      required = true,
      type = Type.STRING
   )
   public String commonHeaderName;
   @ConfigDef(
      defaultValue = "",
      description = "Value of header.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "Request",
      label = "Value",
      required = true,
      type = Type.STRING
   )
   public String commonHeaderValue;

   public String commonHeaderName() {
      return this.commonHeaderName;
   }

   public String commonHeaderValue() {
      return this.commonHeaderValue;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      return issues;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
