package com.streamsets.pipeline.stage.origin.pulsar;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PulsarTopicsSelectorChooserValues extends BaseEnumChooserValues {
   public PulsarTopicsSelectorChooserValues() {
      super(PulsarTopicsSelector.values());
   }
}
