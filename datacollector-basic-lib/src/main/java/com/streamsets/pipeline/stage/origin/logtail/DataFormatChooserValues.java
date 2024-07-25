package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class DataFormatChooserValues extends BaseEnumChooserValues {
   public DataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.JSON, DataFormat.LOG, DataFormat.TEXT});
   }
}
