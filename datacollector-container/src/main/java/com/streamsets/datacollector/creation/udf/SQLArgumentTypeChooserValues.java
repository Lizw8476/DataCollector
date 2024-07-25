package com.streamsets.datacollector.creation.udf;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SQLArgumentTypeChooserValues extends BaseEnumChooserValues {
   public SQLArgumentTypeChooserValues() {
      super(SQLType.class);
   }
}
