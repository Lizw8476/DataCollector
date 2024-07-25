package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class JDBCTypeChooserValues extends BaseEnumChooserValues {
   public JDBCTypeChooserValues() {
      super(JDBCTypes.class);
   }
}
