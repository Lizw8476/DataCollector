package com.streamsets.pipeline.stage.destination.lib;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.lib.generator.parquet.DestinationParquetSchemaSource;

public class DestinationParquetSchemaSourceChooserValues extends BaseEnumChooserValues {
   public DestinationParquetSchemaSourceChooserValues() {
      super(DestinationParquetSchemaSource.class);
   }
}
