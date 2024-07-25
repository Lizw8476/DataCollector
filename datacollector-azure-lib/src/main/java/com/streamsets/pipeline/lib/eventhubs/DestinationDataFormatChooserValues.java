package com.streamsets.pipeline.lib.eventhubs;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class DestinationDataFormatChooserValues extends BaseEnumChooserValues {
   public DestinationDataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.BINARY, DataFormat.JSON, DataFormat.SDC_JSON, DataFormat.TEXT, DataFormat.XML});
   }
}
