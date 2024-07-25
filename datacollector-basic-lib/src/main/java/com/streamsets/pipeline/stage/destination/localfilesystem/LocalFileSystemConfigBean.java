package com.streamsets.pipeline.stage.destination.localfilesystem;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.hdfs.HdfsFileType;
import com.streamsets.pipeline.stage.destination.hdfs.HdfsTargetConfigBean;
import java.util.LinkedList;
import java.util.List;

public class LocalFileSystemConfigBean extends HdfsTargetConfigBean {
   public LocalFileSystemConfigBean() {
      this.hdfsUri = "file:///";
      this.hdfsUser = "";
      this.hdfsConfigs = new LinkedList();
      this.fileType = HdfsFileType.TEXT;
   }

   protected String getConfigBeanPrefix() {
      return "configs.";
   }

   protected void validateStageForWholeFileFormat(Stage.Context context, List issues) {
      if (this.dataFormat == DataFormat.WHOLE_FILE) {
         this.fileType = HdfsFileType.WHOLE_FILE;
      }

      super.validateStageForWholeFileFormat(context, issues);
   }
}
