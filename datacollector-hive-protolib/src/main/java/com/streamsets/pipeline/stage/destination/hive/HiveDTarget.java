package com.streamsets.pipeline.stage.destination.hive;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import java.util.List;
import java.util.Map;

/** @deprecated */
@StageDef(
   version = 1,
   label = "Hive Streaming",
   description = "Writes data to Hive tables using the streaming API. Requires ORC storage format.",
   icon = "hive.png",
   beta = true,
   privateClassLoader = true,
   upgraderDef = "upgrader/HiveDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_cx3_lhh_ht"
)
@Deprecated
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class HiveDTarget extends DTarget {
   @ConfigDef(
      required = true,
      label = "Hive Metastore Thrift URL",
      type = Type.STRING,
      description = "Hive Metastore Thrift URL in the form: thrift://<host>:<port>",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public String hiveUrl;
   @ConfigDef(
      required = true,
      label = "Schema",
      type = Type.STRING,
      defaultValue = "default",
      description = "The Hive schema of the target table. Sometimes also called \"database\".",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public String schema;
   @ConfigDef(
      required = true,
      label = "Table",
      type = Type.STRING,
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public String table;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "/etc/hive/conf",
      label = "Hive Configuration Directory",
      description = "An absolute path or a directory under SDC resources directory to load core-site.xml and hive-site.xml files to configure the Hive.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public String hiveConfDir;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Column Mapping",
      description = "Use to specify additional field mappings when input field name and column name don't match.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   @ListBeanModel
   public List columnMappings;
   @ConfigDef(
      required = true,
      label = "Create Partitions",
      type = Type.BOOLEAN,
      defaultValue = "true",
      description = "Automatically create partitions if they do not exist.",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "HIVE"
   )
   public boolean autoCreatePartitions;
   @ConfigDef(
      required = true,
      label = "Transaction Batch Size",
      type = Type.NUMBER,
      description = "Number of transactions to request per partition batch.",
      defaultValue = "1000",
      min = 2L,
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int txnBatchSize;
   @ConfigDef(
      required = true,
      label = "Max Record Size (KB)",
      type = Type.NUMBER,
      description = "Larger records are sent to error.",
      defaultValue = "128",
      min = 1L,
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int bufferLimitKb;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Hive Configuration",
      description = "Additional configuration properties. Values here override values loaded from config files.",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public Map<String, String> additionalHiveProperties;

   protected Target createTarget() {
      return new HiveTarget(this.hiveUrl, this.schema, this.table, this.hiveConfDir, this.columnMappings, this.autoCreatePartitions, this.txnBatchSize, this.bufferLimitKb, this.additionalHiveProperties);
   }
}
