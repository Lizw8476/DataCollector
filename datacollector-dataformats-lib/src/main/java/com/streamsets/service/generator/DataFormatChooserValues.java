package com.streamsets.service.generator;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class DataFormatChooserValues extends BaseEnumChooserValues {
   public DataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.AVRO, DataFormat.BINARY, DataFormat.DELIMITED, DataFormat.JSON, DataFormat.PARQUET, DataFormat.PROTOBUF, DataFormat.TEXT, DataFormat.SDC_JSON, DataFormat.WHOLE_FILE, DataFormat.XML});
   }
}
