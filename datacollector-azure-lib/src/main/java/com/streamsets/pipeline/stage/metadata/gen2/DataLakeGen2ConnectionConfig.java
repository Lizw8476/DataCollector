package com.streamsets.pipeline.stage.metadata.gen2;

import com.google.common.base.Joiner;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.Groups;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsConnectionConfig;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsMetadataErrors;
import java.io.IOException;
import java.net.URI;
import java.security.PrivilegedExceptionAction;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.RawLocalFileSystem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeGen2ConnectionConfig extends HdfsConnectionConfig {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGen2ConnectionConfig.class);
   private static Joiner JOIN = Joiner.on(".");
   private static final String ADLS_CONFIG_FS_IMPL = "fs.file.impl";
   @ConfigDefBean
   public DataLakeGen2MetadataConfig dataLakeConfig;

   public void init(Stage.Context context, String prefix, List issues) {
      this.conf = new Configuration();
      this.conf.setClass("fs.file.impl", RawLocalFileSystem.class, FileSystem.class);
      this.hdfsUri = this.dataLakeConfig.getAbfsUri(context, issues);
      Map hadoopConfigs = this.dataLakeConfig.getHdfsConfigBeans(context, issues);
      Iterator var5 = hadoopConfigs.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry hadoopConfig = (Map.Entry)var5.next();
         this.conf.set((String)hadoopConfig.getKey(), (String)hadoopConfig.getValue());
      }

      try {
         this.loginUgi = HadoopSecurityUtil.getLoginUser(this.conf);
         this.userUgi = HadoopSecurityUtil.getProxyUser(this.hdfsUser, context, this.loginUgi, issues, Groups.HDFS.name(), JOIN.join(prefix, "hdfsUser", new Object[0]));
      } catch (IOException var8) {
         LOG.error("Can't create UGI", var8);
         issues.add(context.createConfigIssue(Groups.HDFS.name(), null, HdfsMetadataErrors.HDFS_METADATA_005, new Object[]{var8.getMessage(), var8}));
      }

      if (issues.isEmpty()) {
         try {
            this.fs = (FileSystem)this.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               return FileSystem.newInstance(new URI(this.hdfsUri), this.conf);
            });
         } catch (Exception var7) {
            LOG.error("Can't retrieve FileSystem instance", var7);
            issues.add(context.createConfigIssue(Groups.HDFS.name(), null, HdfsMetadataErrors.HDFS_METADATA_005, new Object[]{var7.getMessage(), var7}));
         }

      }
   }
}
