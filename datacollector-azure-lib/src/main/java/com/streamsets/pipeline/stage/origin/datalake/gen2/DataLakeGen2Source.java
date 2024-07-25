package com.streamsets.pipeline.stage.origin.datalake.gen2;

import com.streamsets.pipeline.lib.dirspooler.filesystem.DirectorySpooler;
import com.streamsets.pipeline.lib.dirspooler.filesystem.SpoolDirConfigBean;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFileSystem;
import com.streamsets.pipeline.stage.origin.datalake.AzureDirectorySpooler;
import com.streamsets.pipeline.stage.origin.datalake.AzureHdfsFileSystem;
import com.streamsets.pipeline.stage.origin.hdfs.HdfsSource;

public class DataLakeGen2Source extends HdfsSource {
   public DataLakeGen2SourceConfigBean conf;

   public DataLakeGen2Source(SpoolDirConfigBean spoolDirConf, DataLakeGen2SourceConfigBean dataLakeGen2SourceConfigBean) {
      super(spoolDirConf, dataLakeGen2SourceConfigBean);
      this.conf = dataLakeGen2SourceConfigBean;
   }

   public WrappedFileSystem getFs() {
      return new AzureHdfsFileSystem(super.conf.filePattern, super.conf.pathMatcherMode, super.conf.processSubdirectories, this.hdfsSourceConfigBean.getFileSystem());
   }

   protected DirectorySpooler.Builder getDirectorySpoolerBuilder() {
      return new AzureDirectorySpooler.Builder();
   }
}
