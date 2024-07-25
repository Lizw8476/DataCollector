package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.CountAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.DoubleAvgAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.DoubleMaxAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.DoubleMinAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.DoubleStdDevAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.DoubleSumAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.LongAvgAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.LongMaxAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.LongMinAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.LongSumAggregator;

public enum AggregationFunction implements Label {
   COUNT("COUNT", CountAggregator.class),
   AVG_DOUBLE("AVG (double)", DoubleAvgAggregator.class),
   AVG_INTEGER("AVG (int)", LongAvgAggregator.class),
   STD_DEV("StdDev", DoubleStdDevAggregator.class),
   MIN_DOUBLE("MIN (double)", DoubleMinAggregator.class),
   MIN_INTEGER("MIN (int)", LongMinAggregator.class),
   MAX_DOUBLE("MAX (double)", DoubleMaxAggregator.class),
   MAX_INTEGER("MAX (int)", LongMaxAggregator.class),
   SUM_DOUBLE("SUM (double)", DoubleSumAggregator.class),
   SUM_INTEGER("SUM (int)", LongSumAggregator.class);

   private final String label;
   private final Class klass;

   private AggregationFunction(String label, Class klass) {
      this.label = label;
      this.klass = klass;
   }

   public String getLabel() {
      return this.label;
   }

   public Class getAggregatorClass() {
      return this.klass;
   }

   // $FF: synthetic method
   private static AggregationFunction[] $values() {
      return new AggregationFunction[]{COUNT, AVG_DOUBLE, AVG_INTEGER, STD_DEV, MIN_DOUBLE, MIN_INTEGER, MAX_DOUBLE, MAX_INTEGER, SUM_DOUBLE, SUM_INTEGER};
   }
}
