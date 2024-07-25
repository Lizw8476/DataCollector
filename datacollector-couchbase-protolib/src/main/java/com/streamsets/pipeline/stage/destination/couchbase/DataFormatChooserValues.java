package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class DataFormatChooserValues extends BaseEnumChooserValues {
   public DataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.AVRO, DataFormat.BINARY, DataFormat.DELIMITED, DataFormat.JSON, DataFormat.PROTOBUF, DataFormat.SDC_JSON, DataFormat.TEXT});
   }
}
