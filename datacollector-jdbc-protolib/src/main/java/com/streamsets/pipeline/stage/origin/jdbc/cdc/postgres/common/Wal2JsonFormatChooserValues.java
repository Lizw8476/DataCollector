package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class Wal2JsonFormatChooserValues extends BaseEnumChooserValues {
   public Wal2JsonFormatChooserValues() {
      super(Wal2JsonFormatValues.class);
   }
}
