package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PostgresChangeTypesChooserValues extends BaseEnumChooserValues {
   public PostgresChangeTypesChooserValues() {
      super(PostgresChangeTypeValues.class);
   }
}
