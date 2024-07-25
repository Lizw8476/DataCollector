package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AvroTypeValueChooser extends BaseEnumChooserValues {
   public AvroTypeValueChooser() {
      super(AvroType.class);
   }
}
