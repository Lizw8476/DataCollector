package com.streamsets.pipeline.stage.destination.hbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.hbase.api.common.producer.Groups;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.hbase.api.common.producer.RowKeyStorageTypeChooserValues;
import com.streamsets.pipeline.hbase.api.common.producer.StorageType;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.List;

@GenerateResourceBundle
@StageDef(
   version = 4,
   label = "HBase",
   description = "Writes data to HBase",
   icon = "hbase.png",
   privateClassLoader = true,
   upgrader = HBaseTargetUpgrader.class,
   upgraderDef = "upgrader/HBaseDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pyq_qx5_vr"
)
@ConfigGroups(Groups.class)
public class HBaseDTarget extends DTarget {
   @ConfigDefBean
   public HBaseConnectionConfig hBaseConnectionConfig = new HBaseConnectionConfig();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Row Key",
      description = "Field path for the field in the record that acts as the row key in the table",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "HBASE"
   )
   public String hbaseRowKey;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TEXT",
      label = "Storage Type",
      description = "The storage type for row key",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "HBASE"
   )
   @ValueChooserModel(RowKeyStorageTypeChooserValues.class)
   public StorageType rowKeyStorageType;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields",
      description = "Map record fields to table columns",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "HBASE"
   )
   @ListBeanModel
   public List hbaseFieldColumnMapping;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Missing Field",
      description = "If set, the record will not be treated as error record when a field path is not present in the record or if the field value is null",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "HBASE"
   )
   public boolean ignoreMissingFieldPath;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Implicit Field Mapping",
      description = "If set, field paths will be implicitly mapped to HBase columns; E.g record field cf:a will be inserted in the given HBase table with column family 'cf' and qualifier 'a'",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "HBASE"
   )
   public boolean implicitFieldMapping;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Invalid Column",
      description = "If enabled, field paths that cannot be mapped to column (column family ':' qualifier) will be ignored ",
      dependsOn = "implicitFieldMapping",
      triggeredByValue = {"true"},
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "HBASE"
   )
   public boolean ignoreInvalidColumn;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Validate Table Existence",
      description = "If enabled, write to HBase will obtain a table descriptor to determine if the table exists and validate column family. This requires administrator rights in HBase. Otherwise, error records will be generated if the target table does not exist at runtime.",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "HBASE"
   )
   public boolean validateTableExistence;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Time Basis",
      description = "Time basis to use for cell timestamps. Enter an expression that evaluates to a datetime. To use the processing time, enter ${time:now()}. To use field values, use '${record:value(\"<fieldpath>\")}'. If left blank,system time will be used.",
      displayPosition = 130,
      displayMode = DisplayMode.BASIC,
      group = "HBASE",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String timeDriver;

   protected Target createTarget() {
      return new HBaseTarget(this.hBaseConnectionConfig, this.hbaseRowKey, this.rowKeyStorageType, this.hbaseFieldColumnMapping, this.implicitFieldMapping, this.ignoreMissingFieldPath, this.ignoreInvalidColumn, this.validateTableExistence, this.timeDriver);
   }
}
