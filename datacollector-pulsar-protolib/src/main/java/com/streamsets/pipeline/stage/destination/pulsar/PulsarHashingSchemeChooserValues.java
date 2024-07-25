package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PulsarHashingSchemeChooserValues extends BaseEnumChooserValues {
   public PulsarHashingSchemeChooserValues() {
      super(PulsarHashingScheme.values());
   }
}
