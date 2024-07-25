package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class HdfsSequenceFileCompressionTypeChooserValues extends BaseEnumChooserValues {
   public HdfsSequenceFileCompressionTypeChooserValues() {
      super(HdfsSequenceFileCompressionType.class);
   }
}
