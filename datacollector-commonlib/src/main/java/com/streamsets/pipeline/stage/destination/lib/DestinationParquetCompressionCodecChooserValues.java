package com.streamsets.pipeline.stage.destination.lib;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.DestinationParquetCompressionCodec;

public class DestinationParquetCompressionCodecChooserValues extends BaseEnumChooserValues {
   public DestinationParquetCompressionCodecChooserValues() {
      super(DestinationParquetCompressionCodec.class);
   }
}
