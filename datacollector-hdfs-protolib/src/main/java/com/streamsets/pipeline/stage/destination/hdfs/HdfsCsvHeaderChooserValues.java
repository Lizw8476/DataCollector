package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.CsvHeader;

public class HdfsCsvHeaderChooserValues extends BaseEnumChooserValues {
   public HdfsCsvHeaderChooserValues() {
      super(new CsvHeader[]{CsvHeader.NO_HEADER, CsvHeader.WITH_HEADER});
   }
}
