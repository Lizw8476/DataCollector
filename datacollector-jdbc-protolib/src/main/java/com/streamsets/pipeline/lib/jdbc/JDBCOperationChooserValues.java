package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class JDBCOperationChooserValues extends BaseEnumChooserValues {
   public JDBCOperationChooserValues() {
      super(JDBCOperationType.class);
   }
}
