package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class DataFormatChooserValues extends BaseEnumChooserValues {
   public DataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.AVRO, DataFormat.BINARY, DataFormat.DELIMITED, DataFormat.EXCEL, DataFormat.JSON, DataFormat.PARQUET, DataFormat.PROTOBUF, DataFormat.SDC_JSON, DataFormat.TEXT, DataFormat.WHOLE_FILE, DataFormat.LOG});
   }
}
