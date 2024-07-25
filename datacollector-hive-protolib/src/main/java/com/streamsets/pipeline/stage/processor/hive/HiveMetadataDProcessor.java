package com.streamsets.pipeline.stage.processor.hive;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.lib.hive.FieldPathEL;
import com.streamsets.pipeline.stage.lib.hive.HiveConfigBean;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

@StageDef(
   version = 5,
   label = "Hive Metadata",
   description = "Generates Hive metadata and write information for HDFS",
   icon = "metadata.png",
   outputStreams = HiveMetadataOutputStreams.class,
   privateClassLoader = true,
   onlineHelpRefUrl = "index.html?contextID=task_hpg_pft_zv",
   upgrader = HiveMetadataProcessorUpgrader.class,
   upgraderDef = "upgrader/HiveMetadataDProcessor.yaml"
)
@ConfigGroups(Groups.class)
public class HiveMetadataDProcessor extends DProcessor {
   @ConfigDefBean
   public HiveConfigBean hiveConfigBean;
   @ConfigDef(
      required = false,
      label = "Database Expression",
      type = Type.STRING,
      defaultValue = "${record:attribute('database')}",
      description = "Use an expression language to obtain database name from record. If not set, \"default\" will be applied",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TABLE",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String dbNameEL;
   @ConfigDef(
      required = true,
      label = "Table Name",
      type = Type.STRING,
      defaultValue = "${record:attribute('table_name')}",
      description = "Use an expression to obtain the table name from the record. Note that Hive changes the name to lowercase when creating a table.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      group = "TABLE"
   )
   public String tableNameEL;
   @ConfigDef(
      required = true,
      label = "Partition Configuration",
      type = Type.MODEL,
      defaultValue = "",
      description = "Partition information, often used in PARTITION BY clause in CREATE query.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      group = "TABLE"
   )
   @ListBeanModel
   public List partitionList;
   @ConfigDef(
      required = true,
      label = "External Table",
      type = Type.BOOLEAN,
      defaultValue = "false",
      description = "Will data be stored in external table? If checked, Hive will not use the default location. Otherwise, Hive will use the default location at hive.metastore.warehouse.dir in hive-site.xml",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "TABLE"
   )
   public boolean externalTable;
   @ConfigDef(
      required = false,
      label = "Table Path Template",
      type = Type.STRING,
      defaultValue = "/user/hive/warehouse/${record:attribute('database')}.db/${record:attribute('table_name')}",
      description = "Expression for table path",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "TABLE",
      dependsOn = "externalTable",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String tablePathTemplate;
   @ConfigDef(
      required = false,
      label = "Partition Path Template",
      type = Type.STRING,
      defaultValue = "dt=${record:attribute('dt')}",
      description = "Expression for partition path",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "TABLE",
      dependsOn = "externalTable",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class}
   )
   public String partitionPathTemplate;
   @ConfigDef(
      required = false,
      label = "Column comment",
      type = Type.STRING,
      defaultValue = "",
      description = "Expression that will evaluate to column comment.",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "TABLE",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class, FieldPathEL.class}
   )
   public String commentExpression;
   @ConfigDefBean
   public DecimalDefaultsConfig decimalDefaultsConfig;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${time:now()}",
      label = "Time Basis",
      description = "Time basis to use for a record. Enter an expression that evaluates to a datetime. To use the processing time, enter ${time:now()}. To use field values, use '${record:value(\"<filepath>\")}'.",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String timeDriver;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use for a record.",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Convert Timestamps to String",
      description = "Set this option to convert DATETIME record fields to String",
      displayPosition = 115,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean convertTimesToString;
   @ConfigDef(
      required = false,
      defaultValue = "{}",
      type = Type.MAP,
      label = "Header Attribute Expressions",
      description = "Header attributes to insert into the metadata record output",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "ADVANCED"
   )
   @ListBeanModel
   public Map<String, String> metadataHeaderAttributeConfigs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 10,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(HMPDataFormatChooserValues.class)
   public HMPDataFormat dataFormat;

   public HiveMetadataDProcessor() {
      this.dataFormat = HMPDataFormat.AVRO;
   }

   protected Processor createProcessor() {
      return new HiveMetadataProcessor(this.dbNameEL, this.tableNameEL, this.partitionList, this.externalTable, this.tablePathTemplate, this.partitionPathTemplate, this.hiveConfigBean, this.timeDriver, this.decimalDefaultsConfig, TimeZone.getTimeZone(ZoneId.of(this.timeZoneID)), this.convertTimesToString, this.dataFormat, this.commentExpression, this.metadataHeaderAttributeConfigs);
   }
}
