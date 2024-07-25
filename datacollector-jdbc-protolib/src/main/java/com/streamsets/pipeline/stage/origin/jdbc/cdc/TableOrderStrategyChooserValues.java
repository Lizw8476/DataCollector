package com.streamsets.pipeline.stage.origin.jdbc.cdc;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TableOrderStrategyChooserValues extends BaseEnumChooserValues {
   public TableOrderStrategyChooserValues() {
      super(TableOrderStrategy.class);
   }
}
