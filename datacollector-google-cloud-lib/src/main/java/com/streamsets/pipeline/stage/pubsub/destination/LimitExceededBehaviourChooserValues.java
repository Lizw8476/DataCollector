package com.streamsets.pipeline.stage.pubsub.destination;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class LimitExceededBehaviourChooserValues extends BaseEnumChooserValues {
   public LimitExceededBehaviourChooserValues() {
      super(LimitExceededBehaviour.values());
   }
}
