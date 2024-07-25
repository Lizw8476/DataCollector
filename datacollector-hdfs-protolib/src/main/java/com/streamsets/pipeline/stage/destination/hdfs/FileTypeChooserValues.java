package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class FileTypeChooserValues extends BaseEnumChooserValues {
   public FileTypeChooserValues() {
      super(HdfsFileType.class);
   }
}
