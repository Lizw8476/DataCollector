package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PulsarCompressionTypeChooserValues extends BaseEnumChooserValues {
   public PulsarCompressionTypeChooserValues() {
      super(PulsarCompressionType.values());
   }
}
