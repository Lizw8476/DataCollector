package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.IntervalAlgorithm;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.IntervalEvaluator;
import java.util.function.Function;

public enum TimeoutActionValues implements Label, IntervalEvaluator {
   ConstantRetry("Retry with Constant Backoff", IntervalAlgorithm::constant),
   LinearRetry("Retry with Linear Backoff", IntervalAlgorithm::linear),
   ExponentialRetry("Retry with Exponential Backoff", IntervalAlgorithm::exponential),
   Record("Generate Output Record"),
   Error("Generate Error Record"),
   Abort("Abort Pipeline");

   private final String label;
   private final Function interval;

   private TimeoutActionValues(String label) {
      this(label, null);
   }

   private TimeoutActionValues(String label, Function interval) {
      this.label = label;
      this.interval = interval;
   }

   public String getLabel() {
      return this.label;
   }

   public Function interval() {
      return this.interval;
   }

   // $FF: synthetic method
   private static TimeoutActionValues[] $values() {
      return new TimeoutActionValues[]{ConstantRetry, LinearRetry, ExponentialRetry, Record, Error, Abort};
   }
}
