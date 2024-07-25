package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DestinationAvroSchemaLookupModeChooserValues extends BaseEnumChooserValues {
   public DestinationAvroSchemaLookupModeChooserValues() {
      super(new AvroSchemaLookupMode[]{AvroSchemaLookupMode.SUBJECT, AvroSchemaLookupMode.ID});
   }
}
