package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class FirehoseDestinationChooserValues extends BaseEnumChooserValues {
   public FirehoseDestinationChooserValues() {
      super(FirehoseDestinationType.class);
   }
}
