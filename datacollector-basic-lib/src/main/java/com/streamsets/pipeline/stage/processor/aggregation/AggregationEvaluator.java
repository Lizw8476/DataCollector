package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.Aggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.Aggregators;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.GroupByAggregator;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.SimpleAggregator;
import java.util.Date;

public class AggregationEvaluator {
   private final Processor.Context context;
   private final WindowType windowType;
   private final String timeWindowLabel;
   private final AggregatorConfig config;
   private final Aggregators aggregators;
   private ELEval filterEval;
   private ELEval valueEval;
   private ELEval groupByEval;
   private Aggregator aggregator;
   private boolean groupBy;
   private AggregatorMetric metric;

   public AggregationEvaluator(Processor.Context context, WindowType windowType, String timeWindowLabel, AggregatorConfig config, Aggregators aggregators) {
      this.context = context;
      this.windowType = windowType;
      this.timeWindowLabel = timeWindowLabel;
      this.config = config;
      this.aggregators = aggregators;
      this.init();
   }

   protected void init() {
      AggregationFunction function = this.config.aggregationFunction;
      if (AggregationFunction.COUNT == function) {
         this.config.aggregationExpression = "1";
      }

      if (this.config.filter) {
         this.filterEval = this.context.createELEval("filterPredicate");
      }

      this.valueEval = this.context.createELEval("aggregationExpression");
      this.groupBy = this.config.groupBy;
      if (this.groupBy) {
         this.groupByEval = this.context.createELEval("groupByExpression");
         this.aggregator = this.aggregators.createGroupBy(this.config.aggregationName, function.getAggregatorClass());
      } else {
         this.aggregator = this.aggregators.createSimple(this.config.aggregationName, function.getAggregatorClass());
      }

      this.metric = new AggregatorMetric(this.context, this.windowType, this.timeWindowLabel, this.config, this.aggregator);
   }

   public AggregatorConfig getConfig() {
      return this.config;
   }

   public Aggregator getAggregator() {
      return this.aggregator;
   }

   public AggregatorMetric getMetric() {
      return this.metric;
   }

   public void evaluate(Record record) throws StageException {
      ELVars vars = this.context.createELVars();
      RecordEL.setRecordInContext(vars, record);
      TimeNowEL.setTimeNowInContext(vars, new Date());
      if (this.filterEval == null || (Boolean)this.filterEval.eval(vars, this.config.filterPredicate, Boolean.class)) {
         Number aggregationValue = (Number)this.valueEval.eval(vars, this.config.aggregationExpression, this.aggregator.getValueType());
         if (this.groupBy) {
            String group = (String)this.groupByEval.eval(vars, this.config.groupByExpression, String.class);
            ((GroupByAggregator)this.aggregator).process(group, aggregationValue);
         } else {
            ((SimpleAggregator)this.aggregator).process(aggregationValue);
         }
      }

   }
}
