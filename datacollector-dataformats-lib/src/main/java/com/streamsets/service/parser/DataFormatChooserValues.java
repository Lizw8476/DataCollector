package com.streamsets.service.parser;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DataFormat;

public class DataFormatChooserValues extends BaseEnumChooserValues {
   public DataFormatChooserValues() {
      super(new DataFormat[]{DataFormat.AVRO, DataFormat.BINARY, DataFormat.DATAGRAM, DataFormat.DELIMITED, DataFormat.EXCEL, DataFormat.JSON, DataFormat.LOG, DataFormat.NETFLOW, DataFormat.PARQUET, DataFormat.PROTOBUF, DataFormat.SDC_JSON, DataFormat.SYSLOG, DataFormat.TEXT, DataFormat.WHOLE_FILE, DataFormat.XML});
   }
}
