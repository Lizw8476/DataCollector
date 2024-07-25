package com.streamsets.pipeline.lib.hdfs.common;

import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.datacollector.stage.HadoopConfigurationUtils;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.destination.hdfs.Groups;
import com.streamsets.pipeline.stage.destination.hdfs.HadoopConfigBean;
import java.io.File;
import java.net.URI;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import org.apache.commons.lang.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.hdfs.HdfsConfiguration;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.hadoop.security.UserGroupInformation.AuthenticationMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class HdfsBaseConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsBaseConfigBean.class);
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "File System URI",
      description = "URI for the underlying Hadoop file system. Include the scheme and authority as follows: <scheme>://<authority>",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public String hdfsUri;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Impersonation User",
      description = "If set, Data Collector writes to the underlying Hadoop file system as this user. The Data Collector user must be configured as a proxy user in the file system",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public String hdfsUser;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Kerberos Authentication",
      defaultValue = "false",
      description = "If set, Data Collector uses the Kerberos principal and keytab to connect to the file system.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public boolean hdfsKerberos;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Configuration Files Directory",
      description = "A resource directory or symbolic link with configuration files such as core-site.xml and hdfs-site.xml",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public String hdfsConfDir;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Additional Configuration",
      description = "Additional properties to pass to the underlying Hadoop File System. These properties take precedence over properties in the configuration files in the Configuration Files Directory.",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   @ListBeanModel
   public List<HadoopConfigBean> hdfsConfigs;
   protected Configuration hdfsConfiguration;
   protected UserGroupInformation loginUgi;
   protected UserGroupInformation userUgi;
   protected FileSystem fs;

   protected abstract String getConfigBeanPrefix();

   protected abstract FileSystem createFileSystem() throws Exception;

   protected Configuration getHadoopConfiguration(Stage.Context context, List issues) {
      Configuration conf = new Configuration();
      conf.setClass("fs.file.impl", NonChecksumLocalFileSystem.class, FileSystem.class);
      conf.setBoolean("fs.automatic.close", false);
      HadoopConfigurationUtils.configureHadoopTreatSubjectExternal(conf);
      if (this.hdfsKerberos) {
         conf.set("hadoop.security.authentication", AuthenticationMethod.KERBEROS.name());

         try {
            conf.set("dfs.namenode.kerberos.principal", "hdfs/_HOST@" + HadoopSecurityUtil.getDefaultRealm());
         } catch (Exception var8) {
            if (!this.hdfsConfigs.stream().anyMatch((i) -> {
               return "dfs.namenode.kerberos.principal".equals(i.key);
            })) {
               issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), null, Errors.HADOOPFS_28, new Object[]{var8.toString()}));
            }
         }
      }

      if (this.hdfsConfDir != null && !this.hdfsConfDir.isEmpty()) {
         File hadoopConfigDir = new File(this.hdfsConfDir);
         if ((context.getExecutionMode() == ExecutionMode.CLUSTER_BATCH || context.getExecutionMode() == ExecutionMode.CLUSTER_YARN_STREAMING) && hadoopConfigDir.isAbsolute()) {
            issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsConfDir", Errors.HADOOPFS_45, new Object[]{this.hdfsConfDir}));
         } else {
            if (!hadoopConfigDir.isAbsolute()) {
               hadoopConfigDir = (new File(context.getResourcesDirectory(), this.hdfsConfDir)).getAbsoluteFile();
            }

            if (!hadoopConfigDir.exists()) {
               issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsConfDir", Errors.HADOOPFS_25, new Object[]{hadoopConfigDir.getPath()}));
            } else if (!hadoopConfigDir.isDirectory()) {
               issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsConfDir", Errors.HADOOPFS_26, new Object[]{hadoopConfigDir.getPath()}));
            } else {
               File coreSite = new File(hadoopConfigDir, "core-site.xml");
               if (coreSite.exists()) {
                  if (!coreSite.isFile()) {
                     issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsConfDir", Errors.HADOOPFS_27, new Object[]{coreSite.getPath()}));
                  }

                  conf.addResource(new Path(coreSite.getAbsolutePath()));
               }

               File hdfsSite = new File(hadoopConfigDir, "hdfs-site.xml");
               if (hdfsSite.exists()) {
                  if (!hdfsSite.isFile()) {
                     issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsConfDir", Errors.HADOOPFS_27, new Object[]{hdfsSite.getPath()}));
                  }

                  conf.addResource(new Path(hdfsSite.getAbsolutePath()));
               }
            }
         }
      } else {
         Optional fsDefaultFS = this.hdfsConfigs.stream().filter((item) -> {
            return "fs.defaultFS".equals(item.key);
         }).findFirst();
         if (StringUtils.isEmpty(this.hdfsUri) && !fsDefaultFS.isPresent()) {
            issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsUri", Errors.HADOOPFS_61, new Object[0]));
         }
      }

      Iterator var10 = this.hdfsConfigs.iterator();

      while(var10.hasNext()) {
         HadoopConfigBean configBean = (HadoopConfigBean)var10.next();

         try {
            conf.set(configBean.key, configBean.value.get());
         } catch (StageException var7) {
            issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsConfigs", Errors.HADOOPFS_62, new Object[]{var7.toString()}));
         }
      }

      return conf;
   }

   protected boolean validateHadoopFS(Stage.Context context, List issues) {
      this.hdfsConfiguration = this.getHadoopConfiguration(context, issues);
      boolean validHapoopFsUri = true;
      if (!this.hdfsUri.isEmpty()) {
         if (this.hdfsUri.contains("://")) {
            try {
               new URI(this.hdfsUri);
            } catch (Exception var7) {
               issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), null, Errors.HADOOPFS_22, new Object[]{this.hdfsUri, var7.toString(), var7}));
               validHapoopFsUri = false;
            }

            this.hdfsConfiguration.set("fs.defaultFS", this.hdfsUri);
         } else {
            issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsUri", Errors.HADOOPFS_18, new Object[]{this.hdfsUri}));
            validHapoopFsUri = false;
         }
      } else {
         this.hdfsUri = this.hdfsConfiguration.get("fs.defaultFS");
      }

      if (this.hdfsUri == null || this.hdfsUri.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), null, Errors.HADOOPFS_49, new Object[0]));
         validHapoopFsUri = false;
      }

      StringBuilder logMessage = new StringBuilder();

      try {
         this.loginUgi = HadoopSecurityUtil.getLoginUser(this.hdfsConfiguration);
         this.userUgi = HadoopSecurityUtil.getProxyUser(this.hdfsUser, context, this.loginUgi, issues, Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsUser");
         if (!issues.isEmpty()) {
            return false;
         }

         if (this.hdfsKerberos) {
            logMessage.append("Using Kerberos");
            if (this.loginUgi.getAuthenticationMethod() != AuthenticationMethod.KERBEROS) {
               issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), this.getConfigBeanPrefix() + "hdfsKerberos", Errors.HADOOPFS_00, new Object[]{this.loginUgi.getAuthenticationMethod(), AuthenticationMethod.KERBEROS}));
            }
         } else {
            logMessage.append("Using Simple");
            this.hdfsConfiguration.set("hadoop.security.authentication", AuthenticationMethod.SIMPLE.name());
         }

         if (validHapoopFsUri) {
            this.fs = this.createFileSystem();
         }
      } catch (Exception var6) {
         LOG.info(Errors.HADOOPFS_01.getMessage(), new Object[]{this.hdfsUri, var6.toString(), var6});
         issues.add(context.createConfigIssue(Groups.HADOOP_FS.name(), null, Errors.HADOOPFS_01, new Object[]{this.hdfsUri, String.valueOf(var6), var6}));
         validHapoopFsUri = false;
      }

      return validHapoopFsUri;
   }
}
