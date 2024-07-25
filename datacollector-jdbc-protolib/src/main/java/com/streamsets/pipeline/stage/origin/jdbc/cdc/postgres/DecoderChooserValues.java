package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DecoderChooserValues extends BaseEnumChooserValues {
   public DecoderChooserValues() {
      super(DecoderValues.class);
   }
}
