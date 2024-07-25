package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class BufferingChooserValues extends BaseEnumChooserValues {
   public BufferingChooserValues() {
      super(BufferingValues.class);
   }
}
