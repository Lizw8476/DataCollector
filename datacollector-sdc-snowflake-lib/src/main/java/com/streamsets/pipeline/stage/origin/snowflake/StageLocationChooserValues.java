package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;

public class StageLocationChooserValues extends BaseEnumChooserValues {
   public StageLocationChooserValues() {
      super(StageLocation.class);
   }
}
