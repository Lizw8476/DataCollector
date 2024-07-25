package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class AerospikeCommitLevelChooserValues extends BaseEnumChooserValues {
   public AerospikeCommitLevelChooserValues() {
      super(AerospikeCommitLevel.values());
   }
}
