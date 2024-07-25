package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AggregationFunctionsChooserValues extends BaseEnumChooserValues {
   public AggregationFunctionsChooserValues() {
      super(AggregationFunction.class);
   }
}
