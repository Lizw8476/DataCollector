package com.streamsets.pipeline.stage.origin.datalake.gen1;

import com.streamsets.pipeline.lib.dirspooler.filesystem.DirectorySpooler;
import com.streamsets.pipeline.lib.dirspooler.filesystem.SpoolDirConfigBean;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFileSystem;
import com.streamsets.pipeline.stage.origin.datalake.AzureDirectorySpooler;
import com.streamsets.pipeline.stage.origin.datalake.AzureHdfsFileSystem;
import com.streamsets.pipeline.stage.origin.hdfs.HdfsSource;

public class DataLakeSource extends HdfsSource {
   public DataLakeSourceConfig conf;

   public DataLakeSource(SpoolDirConfigBean spoolDirConf, DataLakeSourceConfig dataLakeSourceConfigBean) {
      super(spoolDirConf, dataLakeSourceConfigBean);
      this.conf = dataLakeSourceConfigBean;
   }

   public WrappedFileSystem getFs() {
      return new AzureHdfsFileSystem(super.conf.filePattern, super.conf.pathMatcherMode, super.conf.processSubdirectories, this.hdfsSourceConfigBean.getFileSystem());
   }

   protected DirectorySpooler.Builder getDirectorySpoolerBuilder() {
      return new AzureDirectorySpooler.Builder();
   }
}
