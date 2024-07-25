package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TransactionIsolationLevelChooserValues extends BaseEnumChooserValues {
   public TransactionIsolationLevelChooserValues() {
      super(TransactionIsolationLevel.class);
   }
}
