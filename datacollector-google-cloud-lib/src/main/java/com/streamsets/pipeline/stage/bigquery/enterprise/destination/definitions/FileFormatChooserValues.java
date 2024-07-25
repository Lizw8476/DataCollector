package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class FileFormatChooserValues extends BaseEnumChooserValues {
   public FileFormatChooserValues() {
      super(BigQueryFileFormat.class);
   }
}
