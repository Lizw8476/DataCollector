package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.google.common.base.Joiner;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.security.PrivilegedExceptionAction;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.RawLocalFileSystem;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.hadoop.security.UserGroupInformation.AuthenticationMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HdfsConnectionConfig {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsConnectionConfig.class);
   private static Joiner JOIN = Joiner.on(".");
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Hadoop FS URI",
      description = "",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HDFS"
   )
   public String hdfsUri;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "HDFS User",
      description = "If set, the data collector will write to HDFS as this user. The data collector user must be configured as a proxy user in HDFS.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "HDFS"
   )
   public String hdfsUser = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Kerberos Authentication",
      defaultValue = "false",
      description = "",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "HDFS"
   )
   public boolean hdfsKerberos;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Hadoop FS Configuration Directory",
      description = "An SDC resource directory or symbolic link with HDFS configuration files core-site.xml and hdfs-site.xml",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "HDFS"
   )
   public String hdfsConfDir;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Hadoop FS Configuration",
      description = "Additional Hadoop properties to pass to the underlying Hadoop FileSystem. These properties have precedence over properties loaded via the 'Hadoop FS Configuration Directory' property.",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "HDFS"
   )
   public Map hdfsConfigs = Collections.emptyMap();
   protected Configuration conf;
   protected UserGroupInformation loginUgi;
   protected UserGroupInformation userUgi;
   protected FileSystem fs;

   public UserGroupInformation getUGI() {
      return this.userUgi;
   }

   public FileSystem getFs() {
      return this.fs;
   }

   public void init(Stage.Context context, String prefix, List issues) {
      this.conf = new Configuration();
      this.conf.setClass("fs.file.impl", RawLocalFileSystem.class, FileSystem.class);
      this.conf.setBoolean("fs.automatic.close", false);
      if (this.hdfsKerberos) {
         this.conf.set("hadoop.security.authentication", AuthenticationMethod.KERBEROS.name());

         try {
            this.conf.set("dfs.namenode.kerberos.principal", "hdfs/_HOST@" + HadoopSecurityUtil.getDefaultRealm());
         } catch (Exception var9) {
            if (!this.hdfsConfigs.containsKey("dfs.namenode.kerberos.principal")) {
               issues.add(context.createConfigIssue(Groups.HDFS.name(), null, HdfsMetadataErrors.HDFS_METADATA_001, new Object[]{var9.toString()}));
            }
         }
      }

      if (this.hdfsConfDir != null && !this.hdfsConfDir.isEmpty()) {
         File hadoopConfigDir = new File(this.hdfsConfDir);
         if (!hadoopConfigDir.isAbsolute()) {
            hadoopConfigDir = (new File(context.getResourcesDirectory(), this.hdfsConfDir)).getAbsoluteFile();
         }

         if (!hadoopConfigDir.exists()) {
            issues.add(context.createConfigIssue(Groups.HDFS.name(), JOIN.join(prefix, "hdfsConfDir", new Object[0]), HdfsMetadataErrors.HDFS_METADATA_002, new Object[]{hadoopConfigDir.getPath()}));
         } else if (!hadoopConfigDir.isDirectory()) {
            issues.add(context.createConfigIssue(Groups.HDFS.name(), JOIN.join(prefix, "hdfsConfDir", new Object[0]), HdfsMetadataErrors.HDFS_METADATA_003, new Object[]{hadoopConfigDir.getPath()}));
         } else {
            File coreSite = new File(hadoopConfigDir, "core-site.xml");
            if (coreSite.exists()) {
               if (!coreSite.isFile()) {
                  issues.add(context.createConfigIssue(Groups.HDFS.name(), JOIN.join(prefix, "hdfsConfDir", new Object[0]), HdfsMetadataErrors.HDFS_METADATA_004, new Object[]{coreSite.getPath()}));
               }

               this.conf.addResource(new Path(coreSite.getAbsolutePath()));
            }

            File hdfsSite = new File(hadoopConfigDir, "hdfs-site.xml");
            if (hdfsSite.exists()) {
               if (!hdfsSite.isFile()) {
                  issues.add(context.createConfigIssue(Groups.HDFS.name(), JOIN.join(prefix, "hdfsConfDir", new Object[0]), HdfsMetadataErrors.HDFS_METADATA_004, new Object[]{hdfsSite.getPath()}));
               }

               this.conf.addResource(new Path(hdfsSite.getAbsolutePath()));
            }
         }
      }

      if (StringUtils.isEmpty(this.hdfsUri)) {
         this.hdfsUri = this.conf.get("fs.defaultFS");
      }

      Iterator var10 = this.hdfsConfigs.entrySet().iterator();

      while(var10.hasNext()) {
         Map.Entry config = (Map.Entry)var10.next();
         this.conf.set((String)config.getKey(), (String)config.getValue());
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

   public void destroy() {
      try {
         if (this.fs != null) {
            this.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               this.fs.close();
               return null;
            });
         }
      } catch (InterruptedException | IOException var2) {
         LOG.error("Ignoring exception when closing HDFS client", var2);
      }

   }
}
