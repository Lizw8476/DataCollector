package com.streamsets.pipeline.stage.lib.common.snowflake;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.stage.config.data.fileformat.FileFormat;

public class SnowflakeFileFormatChooserValues extends BaseEnumChooserValues {
   public SnowflakeFileFormatChooserValues() {
      super(new FileFormat[]{FileFormat.CSV, FileFormat.PARQUET, FileFormat.JSON});
   }
}
