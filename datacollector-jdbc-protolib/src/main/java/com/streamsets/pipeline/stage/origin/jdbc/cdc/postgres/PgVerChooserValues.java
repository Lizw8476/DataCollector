package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PgVerChooserValues extends BaseEnumChooserValues {
   public PgVerChooserValues() {
      super(PgVersionValues.class);
   }
}
