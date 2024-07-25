package com.streamsets.pipeline.stage.destination.bigtable;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TimeBasisChooserValues extends BaseEnumChooserValues {
   public TimeBasisChooserValues() {
      super(new TimeBasis[]{TimeBasis.PIPELINE_START, TimeBasis.BATCH_START, TimeBasis.SYSTEM_TIME, TimeBasis.FROM_RECORD});
   }
}
