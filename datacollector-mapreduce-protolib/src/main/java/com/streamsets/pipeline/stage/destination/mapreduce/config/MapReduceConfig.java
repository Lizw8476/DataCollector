package com.streamsets.pipeline.stage.destination.mapreduce.config;

import com.google.common.base.Joiner;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.datacollector.stage.HadoopConfigurationUtils;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.destination.mapreduce.Groups;
import com.streamsets.pipeline.stage.destination.mapreduce.MapReduceErrors;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.hadoop.security.UserGroupInformation.AuthenticationMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapReduceConfig {
   private static final Logger LOG = LoggerFactory.getLogger(MapReduceConfig.class);
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/etc/hadoop/conf/",
      label = "MapReduce Configuration Directory",
      description = "Directory containing configuration files for MapReduce (core-site.xml, yarn-site.xml, hdfs-site.xml and mapred-site.xml)",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "MAPREDUCE"
   )
   public String mapReduceConfDir;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "MapReduce Configuration",
      description = "Additional Hadoop properties to pass to the underlying Hadoop Configuration. These properties have precedence over properties loaded via the 'MapReduce Configuration Directory' property.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "MAPREDUCE"
   )
   public Map<String, String> mapreduceConfigs;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "MapReduce User",
      description = "If set, Data Collector will start the MapReduce job as this user. The Data Collector user must be configured as a proxy user in the cluster.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "MAPREDUCE"
   )
   public String mapreduceUser;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Kerberos Authentication",
      defaultValue = "false",
      description = "",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "MAPREDUCE"
   )
   public boolean kerberos;
   private Configuration configuration;
   private UserGroupInformation loginUgi;
   private UserGroupInformation userUgi;

   public Configuration getConfiguration() {
      return this.configuration;
   }

   public UserGroupInformation getUGI() {
      return this.userUgi;
   }

   public List init(Stage.Context context, String prefix) {
      List issues = new ArrayList();
      File confDir = new File(this.mapReduceConfDir);
      if (!confDir.isAbsolute()) {
         confDir = (new File(context.getResourcesDirectory(), this.mapReduceConfDir)).getAbsoluteFile();
      }

      this.configuration = new Configuration();
      if (!confDir.exists()) {
         issues.add(context.createConfigIssue(Groups.MAPREDUCE.name(), Joiner.on(".").join(prefix, "mapReduceConfDir", new Object[0]), MapReduceErrors.MAPREDUCE_0003, new Object[]{confDir.getAbsolutePath()}));
         return issues;
      } else {
         this.addResourceFileToConfig(prefix, confDir, "core-site.xml", context, issues);
         this.addResourceFileToConfig(prefix, confDir, "hdfs-site.xml", context, issues);
         this.addResourceFileToConfig(prefix, confDir, "yarn-site.xml", context, issues);
         this.addResourceFileToConfig(prefix, confDir, "mapred-site.xml", context, issues);
         Iterator var5 = this.mapreduceConfigs.entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry entry = (Map.Entry)var5.next();
            this.configuration.set((String)entry.getKey(), (String)entry.getValue());
         }

         HadoopConfigurationUtils.configureHadoopTreatSubjectExternal(this.configuration);

         try {
            this.loginUgi = HadoopSecurityUtil.getLoginUser(this.configuration);
            this.userUgi = HadoopSecurityUtil.getProxyUser(this.mapreduceUser, context, this.loginUgi, issues, Groups.MAPREDUCE.name(), Joiner.on(".").join(prefix, "mapreduceUser", new Object[0]));
            if (this.kerberos) {
               if (this.loginUgi.getAuthenticationMethod() != AuthenticationMethod.KERBEROS) {
                  issues.add(context.createConfigIssue(Groups.MAPREDUCE.name(), Joiner.on(".").join(prefix, "kerberos", new Object[0]), MapReduceErrors.MAPREDUCE_0006, new Object[]{this.loginUgi.getAuthenticationMethod(), AuthenticationMethod.KERBEROS}));
               }
            } else {
               this.configuration.set("hadoop.security.authentication", AuthenticationMethod.SIMPLE.name());
            }
         } catch (IOException var7) {
            LOG.error("Can't initialize kerberos", var7);
            issues.add(context.createConfigIssue(Groups.MAPREDUCE.name(), null, MapReduceErrors.MAPREDUCE_0000, new Object[]{var7.getMessage()}));
         }

         return issues;
      }
   }

   private void addResourceFileToConfig(String prefix, File confDir, String file, Stage.Context context, List issues) {
      File confFile = new File(confDir.getAbsolutePath(), file);
      if (!confFile.exists()) {
         issues.add(context.createConfigIssue(Groups.MAPREDUCE.name(), Joiner.on(".").join(prefix, "mapReduceConfDir", new Object[0]), MapReduceErrors.MAPREDUCE_0002, new Object[]{confFile.getAbsolutePath()}));
      } else {
         LOG.debug("Loading configuration file: {}", confFile.getAbsoluteFile());
         this.configuration.addResource(new Path(confFile.getAbsolutePath()));
      }

   }
}
