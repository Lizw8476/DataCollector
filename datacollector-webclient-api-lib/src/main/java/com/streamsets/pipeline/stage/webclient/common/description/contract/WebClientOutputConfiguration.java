package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;

public interface WebClientOutputConfiguration {
   int maxBatchSize();

   int maxBatchWaitTime();

   String outputField();

   MultipleValuesBehavior multipleValuesBehavior();

   MissingValuesBehavior missingValuesBehavior();
}
