package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CompressionChooserValues extends BaseEnumChooserValues {
   public CompressionChooserValues() {
      super(CompressionMode.class);
   }
}
