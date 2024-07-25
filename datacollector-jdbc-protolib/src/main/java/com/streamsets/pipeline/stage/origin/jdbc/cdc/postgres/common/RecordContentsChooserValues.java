package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class RecordContentsChooserValues extends BaseEnumChooserValues {
   public RecordContentsChooserValues() {
      super(RecordContentsValues.class);
   }
}
