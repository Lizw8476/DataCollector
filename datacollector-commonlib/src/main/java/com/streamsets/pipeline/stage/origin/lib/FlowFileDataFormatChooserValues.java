package com.streamsets.pipeline.stage.origin.lib;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class FlowFileDataFormatChooserValues extends BaseEnumChooserValues {
   public FlowFileDataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.AVRO, DataFormat.BINARY, DataFormat.DATAGRAM, DataFormat.DELIMITED, DataFormat.JSON, DataFormat.LOG, DataFormat.PROTOBUF, DataFormat.TEXT, DataFormat.XML});
   }
}
