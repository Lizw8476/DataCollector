package com.streamsets.pipeline.stage.destination.webclient.description;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientOutputConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import java.util.List;

public class WebClientDestinationOutputConfigurationBean extends WebClientOutputConfigurationBean {
   public int maxBatchSize() {
      return 0;
   }

   public int maxBatchWaitTime() {
      return 0;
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
      return issues;
   }
}
