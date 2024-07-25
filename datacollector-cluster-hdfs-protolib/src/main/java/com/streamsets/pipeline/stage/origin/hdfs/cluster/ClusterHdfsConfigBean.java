package com.streamsets.pipeline.stage.origin.hdfs.cluster;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;
import java.util.Map;

public class ClusterHdfsConfigBean {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Format of data in the files",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Hadoop FS URI",
      description = "Include the Hadoop FS scheme and authority: <scheme>://<authority> (for example hdfs://nameservice).",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public String hdfsUri;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Input Paths",
      description = "Location of the input data to be read",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public List hdfsDirLocations;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Include All Subdirectories",
      defaultValue = "true",
      description = "Reads all subdirectories within the input paths",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public boolean recursive;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Produce Single Record",
      description = "Generates a single record for multiple objects within a message",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "HADOOP_FS"
   )
   public boolean produceSingleRecordPerMessage;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Kerberos Authentication",
      defaultValue = "false",
      description = "",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public boolean hdfsKerberos;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Hadoop FS Configuration Directory",
      description = "An SDC resource directory or symbolic link with Hadoop configuration files core-site.xml, hdfs-site.xml, yarn-site.xml, and mapred-site.xml",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public String hdfsConfDir;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Hadoop FS User",
      description = "If set, the data collector will read from Hadoop FS as this user. The data collector user must be configured as a proxy user in Hadoop FS.",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public String hdfsUser;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Hadoop FS Configuration",
      description = "Additional Hadoop properties to pass to the underlying Hadoop FileSystem",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "HADOOP_FS"
   )
   public Map<String, String> hdfsConfigs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (records)",
      description = "Max number of records per batch",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "HADOOP_FS",
      min = 1L,
      max = 2147483647L
   )
   public int maxBatchSize;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Access Key ID",
      description = "AWS access key ID",
      group = "S3",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue awsAccessKey = () -> {
      return "";
   };
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Secret Access Key",
      description = "AWS secret access key",
      group = "S3",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue awsSecretKey = () -> {
      return "";
   };
}
