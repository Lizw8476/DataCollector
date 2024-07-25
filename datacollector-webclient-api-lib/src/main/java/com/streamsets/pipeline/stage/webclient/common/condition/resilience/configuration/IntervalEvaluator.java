package com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration;

import java.util.function.Function;

public interface IntervalEvaluator {
   Function interval();
}
