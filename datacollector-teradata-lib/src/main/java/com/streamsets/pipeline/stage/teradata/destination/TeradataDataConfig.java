package com.streamsets.pipeline.stage.teradata.destination;

import com.google.common.base.Preconditions;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.teradata.destination.definitions.FileFormatChooserValues;
import com.streamsets.pipeline.stage.teradata.destination.definitions.PrimaryKeyInformationLocation;
import com.streamsets.pipeline.stage.teradata.destination.definitions.PrimaryKeyInformationLocationChooserValues;
import com.streamsets.pipeline.stage.teradata.destination.definitions.TeradataColumnType;
import com.streamsets.pipeline.stage.teradata.destination.definitions.TeradataDataConfigs;
import com.streamsets.pipeline.stage.teradata.destination.definitions.TeradataFileFormat;
import com.streamsets.stage.config.TableKeyBean;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.data.fileformat.FileFormatConfig;
import com.streamsets.stage.config.data.fileformat.ParquetFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.StringSerializableFileFormatConfig;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.utils.EntityValidator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.apache.commons.lang3.StringUtils;

public class TeradataDataConfig implements TeradataDataConfigs {
   @ConfigDef(
      required = true,
      defaultValue = "CSV",
      type = Type.MODEL,
      label = "Staging File Format",
      displayPosition = 5,
      group = "FILE_FORMAT"
   )
   @ValueChooserModel(FileFormatChooserValues.class)
   public TeradataFileFormat fileFormat;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"CSV"}
)}
   )
   public CsvFileFormatConfig csvFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"PARQUET"}
)}
   )
   public ParquetFileFormatConfig parquetFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"CSV"}
)}
   )
   public StringSerializableFileFormatConfig stringSerializableFileFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/",
      label = "Row Field",
      description = "Map or list-map field to use as the basis for the generated row",
      displayPosition = 15,
      group = "DATA"
   )
   public String rowFieldPath;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Column Fields to Ignore",
      description = "Comma separated fields to ignore. Field names are case sensitive.",
      displayPosition = 20,
      group = "DATA"
   )
   public String ignoreFields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Enable Data Drift",
      description = "Creates new columns in existing tables when new fields appear in records",
      displayPosition = 210,
      group = "DESTINATION"
   )
   public boolean dataDriftEnabled;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Create New Columns as String",
      description = "Instead of inferring the data type from each field, create all new columns as String",
      displayPosition = 220,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean alwaysCreateStringColumns;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Missing Fields",
      description = "Uses a default value for missing fields instead of creating an error record. Uses the default value defined for the expected data type",
      displayPosition = 20,
      group = "DATA_DEFAULTS"
   )
   public boolean ignoreMissingFields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Fields with Invalid Types",
      description = "Replaces data of an invalid data type instead of generating an error record. Uses the specified default value for the expected data type",
      displayPosition = 30,
      group = "DATA_DEFAULTS"
   )
   public boolean ignoreFieldsWithInvalidTypes;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Merge CDC Data",
      description = "Merges change data capture (CDC) data into tables. Select when processing CDC data using a CDC-enabled origin.",
      displayPosition = 50,
      group = "DATA"
   )
   public boolean cdcData;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "HEADER",
      label = "Primary Key Location",
      displayPosition = 55,
      group = "DATA",
      dependencies = {@Dependency(
   configName = "cdcData",
   triggeredByValues = {"true"}
)}
   )
   @ValueChooserModel(PrimaryKeyInformationLocationChooserValues.class)
   public PrimaryKeyInformationLocation pkLocation;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Table Key Columns",
      description = "List the key columns for each table",
      displayPosition = 60,
      group = "DATA",
      dependencies = {@Dependency(
   configName = "pkLocation",
   triggeredByValues = {"TABLE"}
)}
   )
   @ListBeanModel
   public List tableKeyBeans;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Numeric Types Default",
      description = "Used for missing, ignored and invalid fields. Applicable to any numeric type.",
      displayPosition = 120,
      group = "DATA_DEFAULTS"
   )
   public String numberDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Float Default",
      description = "Used for missing, ignored and invalid fields. Applicable to any floating point type.",
      displayPosition = 130,
      group = "DATA_DEFAULTS"
   )
   public String floatDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Decimal Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 140,
      group = "DATA_DEFAULTS"
   )
   public String decimalDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Time Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 150,
      group = "DATA_DEFAULTS"
   )
   public String timeDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Date Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 160,
      group = "DATA_DEFAULTS"
   )
   public String dateDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Timestamp Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 160,
      group = "DATA_DEFAULTS"
   )
   public String timestampDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Timestamp Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 180,
      group = "DATA_DEFAULTS"
   )
   public String zonedDatetimeDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "String Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 190,
      group = "DATA_DEFAULTS"
   )
   public String stringDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Character Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 200,
      group = "DATA_DEFAULTS"
   )
   public String charDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Binary Default",
      description = "Used for missing, ignored and invalid fields. It must be an Hexadecimal value without the '0X' prefix",
      displayPosition = 210,
      group = "DATA_DEFAULTS"
   )
   public String binaryDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Interval Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 220,
      group = "DATA_DEFAULTS"
   )
   public String intervalDefault;
   private Map cdcKeyColumnsAllTables;
   private Set ignoreFieldsSet;

   public TeradataDataConfig() {
      this.fileFormat = TeradataFileFormat.CSV;
      this.tableKeyBeans = new ArrayList();
   }

   public boolean isDataDriftEnabled() {
      return this.dataDriftEnabled;
   }

   public boolean isAlwaysCreateVarcharColumns() {
      return this.alwaysCreateStringColumns;
   }

   public Set getIgnoreFields() {
      if (this.ignoreFieldsSet == null) {
         this.ignoreFieldsSet = ImmutableSet.copyOf(Splitter.on(",").trimResults().split(this.ignoreFields));
      }

      return (Set)this.ignoreFieldsSet.stream().map(String::toLowerCase).collect(Collectors.toSet());
   }

   public boolean isUpperCaseSchema() {
      return false;
   }

   public String getRowFieldPath() {
      return this.rowFieldPath;
   }

   public boolean isIgnoreMissingFields() {
      return this.ignoreMissingFields;
   }

   private String getDefaultValue(TeradataColumnType columnType) {
      Preconditions.checkNotNull(columnType, "columnType cannot be NULL");
      String defaultValue = null;
      switch (columnType) {
         case BF:
         case BV:
         case BO:
            defaultValue = this.binaryDefault;
            break;
         case CF:
            defaultValue = this.charDefault;
            break;
         case CV:
         case CO:
            defaultValue = this.stringDefault;
            break;
         case D:
            defaultValue = this.decimalDefault;
            break;
         case I8:
         case I:
         case N:
         case I1:
         case I2:
            defaultValue = this.numberDefault;
            break;
         case F:
            defaultValue = this.floatDefault;
            break;
         case AT:
            defaultValue = this.timeDefault;
            break;
         case DA:
            defaultValue = this.dateDefault;
            break;
         case TS:
         case TZ:
            defaultValue = this.timestampDefault;
            break;
         case SZ:
            defaultValue = this.zonedDatetimeDefault;
            break;
         case SC:
         case MS:
         case MI:
         case HR:
         case HM:
         case HS:
         case DY:
         case DH:
         case DM:
         case DS:
         case MO:
         case YM:
         case YR:
            defaultValue = this.intervalDefault;
            break;
         default:
            throw new IllegalArgumentException(String.format("Unexpected columnType '%s'", columnType));
      }

      return defaultValue;
   }

   public String getMissingValue(ColumnType columnType) {
      return this.getDefaultValue((TeradataColumnType)columnType);
   }

   public boolean isIgnoreFieldsWithInvalidTypes() {
      return this.ignoreFieldsWithInvalidTypes;
   }

   public String getInvalidValue(ColumnType columnType) {
      return this.getDefaultValue((TeradataColumnType)columnType);
   }

   public boolean isCdcData() {
      return this.cdcData;
   }

   public Map getCdcKeyColumnsAllTables() {
      return this.cdcKeyColumnsAllTables;
   }

   public List getPrimaryKeyColumns(String table) {
      return table != null && !table.isEmpty() ? (List)this.cdcKeyColumnsAllTables.get(table) : Collections.emptyList();
   }

   public boolean isPKMetadataFromJdbcHeader() {
      return !this.isCdcData() || this.pkLocation.equals(PrimaryKeyInformationLocation.HEADER);
   }

   public void addPrimaryKeyColumns(String table, List cdcKeyColumns) {
      if (this.isPKMetadataFromJdbcHeader()) {
         cdcKeyColumns.forEach((cdcKeyColumn) -> {
            if (!this.cdcKeyColumnsAllTables.containsKey(table) || !((List)this.cdcKeyColumnsAllTables.get(table)).contains(cdcKeyColumn)) {
               ((List)this.cdcKeyColumnsAllTables.computeIfAbsent(table, (k) -> {
                  return new ArrayList();
               })).add(cdcKeyColumn);
            }

         });
      }

   }

   public List getPKInformation(Stage.Context context, DataSource dataSource) {
      List issues = new ArrayList();
      this.cdcKeyColumnsAllTables = new TreeMap(String.CASE_INSENSITIVE_ORDER);
      if (!this.isPKMetadataFromJdbcHeader()) {
         Iterator var4 = this.tableKeyBeans.iterator();

         while(var4.hasNext()) {
            TableKeyBean tableKeyBean = (TableKeyBean)var4.next();
            String keyBeanTable = tableKeyBean.getTable();
            if (StringUtils.isEmpty(keyBeanTable)) {
               issues.add(context.createConfigIssue("DATA", "config.data.tableKeyBeans", Errors.TERADATA_10, new Object[0]));
            } else if (!EntityValidator.validate(keyBeanTable)) {
               issues.add(context.createConfigIssue("DATA", "config.data.tableKeyBeans", Errors.TERADATA_11, new Object[]{keyBeanTable}));
            } else {
               this.cdcKeyColumnsAllTables.put(keyBeanTable.toLowerCase(), tableKeyBean.getKeyColumns());
            }

            if (!issues.isEmpty()) {
               this.cdcKeyColumnsAllTables = null;
               break;
            }
         }
      }

      return issues;
   }

   public FileFormat getFileFormat() {
      return FileFormat.valueOf(this.fileFormat.name());
   }

   public FileFormatConfig getFileFormatConfig() {
      switch (this.getFileFormat()) {
         case CSV:
            return this.csvFileFormatConfig;
         case PARQUET:
            return this.parquetFileFormatConfig;
         default:
            return null;
      }
   }

   public CsvFileFormatConfig getCsvFileFormatConfig() {
      return this.csvFileFormatConfig;
   }

   public ParquetFileFormatConfig getParquetFileFormatConfig() {
      return this.parquetFileFormatConfig;
   }

   public StringSerializableFileFormatConfig getStringSerializableFileFormatConfig() {
      this.stringSerializableFileFormatConfig.nullValue = "";
      return this.stringSerializableFileFormatConfig;
   }

   public boolean replicateDecimalValues() {
      return false;
   }
}
