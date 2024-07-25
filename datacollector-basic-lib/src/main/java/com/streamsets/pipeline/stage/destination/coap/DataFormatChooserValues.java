package com.streamsets.pipeline.stage.destination.coap;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class DataFormatChooserValues extends BaseEnumChooserValues {
   public DataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.BINARY, DataFormat.JSON, DataFormat.SDC_JSON, DataFormat.TEXT});
   }
}
