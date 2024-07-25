package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class JdbcRecordTypeChooserValues extends BaseEnumChooserValues {
   public JdbcRecordTypeChooserValues() {
      super(JdbcRecordType.class);
   }
}
