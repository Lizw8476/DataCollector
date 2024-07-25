package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PriorityChooserValues extends BaseEnumChooserValues {
   public PriorityChooserValues() {
      super(Priority.values());
   }
}
