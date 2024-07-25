package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.BatchStatement;
import com.datastax.driver.core.BatchStatement.Type;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class BatchTypeChooserValues extends BaseEnumChooserValues {
   public BatchTypeChooserValues() {
      super(new BatchStatement.Type[]{Type.LOGGED, Type.UNLOGGED});
   }
}
