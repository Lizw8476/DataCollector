package com.streamsets.pipeline.stage.processor.aggregation;

import com.codahale.metrics.Gauge;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.Aggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.GroupByAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.GroupByValueGaugeList;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.SimpleAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.SimpleValueGaugeMap;
import java.util.List;
import java.util.Map;

public class AggregatorMetric {
   private final List gaugeData;
   private final Gauge gauge;

   public AggregatorMetric(Processor.Context context, WindowType windowType, String timeWindowLabel, AggregatorConfig config, Aggregator aggregator) {
      this.gauge = context.createGauge(config.aggregationName);
      ((Map)this.gauge.getValue()).put("title", config.aggregationTitle);
      ((Map)this.gauge.getValue()).put("windowType", windowType.toString());
      ((Map)this.gauge.getValue()).put("timeWindow", timeWindowLabel);
      ((Map)this.gauge.getValue()).put("yAxis", config.aggregationFunction.getLabel());
      if (aggregator instanceof SimpleAggregator) {
         this.gaugeData = ImmutableList.of(ImmutableMap.of("value", new SimpleValueGaugeMap(windowType, (SimpleAggregator)aggregator)));
      } else {
         this.gaugeData = new GroupByValueGaugeList(windowType, (GroupByAggregator)aggregator);
      }

      ((Map)this.gauge.getValue()).put("data", this.gaugeData);
   }

   public Gauge getGauge() {
      return this.gauge;
   }

   public List getGaugeData() {
      return this.gaugeData;
   }
}
