package com.streamsets.pipeline.stage.origin.hdfs;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.hdfs.common.HdfsBaseConfigBean;
import java.net.URI;
import java.security.PrivilegedExceptionAction;
import java.util.List;
import org.apache.hadoop.fs.FileSystem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HdfsSourceConfigBean extends HdfsBaseConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsSourceConfigBean.class);
   private static final int ONE = 1;

   protected String getConfigBeanPrefix() {
      return "hdfsSourceConfigBean.";
   }

   public void init(Stage.Context context, List issues) {
      this.validateHadoopFS(context, issues);
   }

   public FileSystem getFileSystem() {
      return this.fs;
   }

   protected FileSystem createFileSystem() throws Exception {
      try {
         return (FileSystem)this.userUgi.doAs(new PrivilegedExceptionAction() {
            public FileSystem run() throws Exception {
               return FileSystem.get(new URI(HdfsSourceConfigBean.this.hdfsUri), HdfsSourceConfigBean.this.hdfsConfiguration);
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
