package com.streamsets.pipeline.stage.origin.datalake.gen2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.conf.DataLakeGen2BaseConfig;
import com.streamsets.pipeline.stage.origin.hdfs.HdfsSourceConfigBean;
import java.net.URI;
import java.security.PrivilegedExceptionAction;
import java.util.List;
import org.apache.hadoop.fs.FileSystem;

public class DataLakeGen2SourceConfigBean extends HdfsSourceConfigBean {
   @ConfigDefBean
   public DataLakeGen2BaseConfig dataLakeConfig;

   public void init(Stage.Context context, List issues) {
      this.dataLakeConfig.init(this, context, issues);
      super.init(context, issues);
   }

   protected FileSystem createFileSystem() throws Exception {
      try {
         return (FileSystem)this.userUgi.doAs(new PrivilegedExceptionAction() {
            public FileSystem run() throws Exception {
               return FileSystem.newInstance(new URI(DataLakeGen2SourceConfigBean.this.hdfsUri), DataLakeGen2SourceConfigBean.this.hdfsConfiguration);
            }
         });
      } catch (RuntimeException var3) {
         Throwable cause = var3.getCause();
         if (cause instanceof Exception) {
            throw (Exception)cause;
         } else {
            throw var3;
         }
      }
   }
}
