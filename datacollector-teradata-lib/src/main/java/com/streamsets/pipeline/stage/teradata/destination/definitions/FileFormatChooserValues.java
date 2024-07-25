package com.streamsets.pipeline.stage.teradata.destination.definitions;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class FileFormatChooserValues extends BaseEnumChooserValues {
   public FileFormatChooserValues() {
      super(TeradataFileFormat.class);
   }
}
