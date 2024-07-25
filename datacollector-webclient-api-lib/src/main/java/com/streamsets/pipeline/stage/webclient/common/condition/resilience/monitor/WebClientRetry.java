package com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor;

public interface WebClientRetry {
   long backoffTime();

   long waitTime();
}
