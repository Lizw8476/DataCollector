package com.streamsets.pipeline.stage.processor.schemagen.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SchemaTypeValueChooser extends BaseEnumChooserValues {
   public SchemaTypeValueChooser() {
      super(SchemaType.class);
   }
}
