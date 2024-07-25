package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class FirehoseDataFormatChooserValues extends BaseEnumChooserValues {
   public FirehoseDataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.JSON, DataFormat.DELIMITED});
   }
}
