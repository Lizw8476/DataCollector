package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class RingBufferWaitStrategyChooserValues extends BaseEnumChooserValues {
   public RingBufferWaitStrategyChooserValues() {
      super(RingBufferWaitStrategyValues.class);
   }
}
