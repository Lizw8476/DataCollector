package com.streamsets.pipeline.stage.destination.lib;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DestinationParquetFormatVersion;

public class DestinationParquetFormatVersionChooserValues extends BaseEnumChooserValues {
   public DestinationParquetFormatVersionChooserValues() {
      super(DestinationParquetFormatVersion.class);
   }
}
