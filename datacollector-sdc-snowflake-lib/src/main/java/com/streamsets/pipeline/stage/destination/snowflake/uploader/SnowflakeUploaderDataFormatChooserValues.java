package com.streamsets.pipeline.stage.destination.snowflake.uploader;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.stage.destination.snowflake.DataFormat;

public class SnowflakeUploaderDataFormatChooserValues extends BaseEnumChooserValues {
   public SnowflakeUploaderDataFormatChooserValues() {
      super(DataFormat.class);
   }
}
