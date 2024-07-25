package com.streamsets.pipeline.stage.destination.cassandra;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class CompressionChooserValues extends BaseEnumChooserValues {
   public CompressionChooserValues() {
      super(CassandraCompressionCodec.class);
   }
}
