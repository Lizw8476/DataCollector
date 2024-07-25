package com.streamsets.pipeline.stage.bigquery.enterprise.destination;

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
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.BigQueryColumnType;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.BigQueryFileFormat;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.ColumnMode;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.ColumnModeChooserValues;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.DataToSchemaGenerator;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.DataToSchemaGeneratorChooserValues;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.FileFormatChooserValues;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.PrimaryKeyInformationLocation;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.PrimaryKeyInformationLocationChooserValues;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.fileformat.BigQueryCsvFileFormatConfig;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryTypeHandler;
import com.streamsets.stage.config.TableKeyBean;
import com.streamsets.stage.config.data.fileformat.AvroFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.data.fileformat.JsonFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.ParquetFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.StringSerializableFileFormatConfig;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.utils.EntityValidator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.sql.DataSource;
import org.apache.commons.lang3.StringUtils;

public class BigQueryDataConfigs implements TargetDataConfigs {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Schema Generator",
      description = "Schema generator to use. When BigQuery is selected, the destination generates the staged file and leaves the schema generation to BigQuery. Otherwise, the destination generates the schema.",
      displayPosition = 4,
      defaultValue = "SDC",
      displayMode = DisplayMode.BASIC,
      group = "DATA"
   )
   @ValueChooserModel(DataToSchemaGeneratorChooserValues.class)
   public DataToSchemaGenerator dataToSchemaGenerator;
   @ConfigDef(
      required = true,
      defaultValue = "CSV",
      type = Type.MODEL,
      label = "Staging File Format",
      displayPosition = 5,
      group = "FILE_FORMAT"
   )
   @ValueChooserModel(FileFormatChooserValues.class)
   public BigQueryFileFormat fileFormat;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"CSV"}
)}
   )
   public BigQueryCsvFileFormatConfig csvFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"JSON"}
)}
   )
   public JsonFileFormatConfig jsonFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"AVRO"}
)}
   )
   public AvroFileFormatConfig avroFileFormatConfig;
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
   triggeredByValues = {"CSV", "JSON"}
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
      description = "Comma separated fields to ignore. Field names are case sensitive",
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
      group = "TABLE_DEFINITION"
   )
   public boolean dataDriftEnabled;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Create New Columns as String",
      description = "Instead of inferring the data type from each field, create all new columns as String",
      displayPosition = 211,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean alwaysCreateStringColumns;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NULLABLE",
      label = "New Columns Mode",
      description = "Mode for new columns created in new tables. New columns in new tables can be created as Required or Nullable columns. New columns in existing tables are always created as Nullable columns, regardless of this property.",
      displayPosition = 215,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "^config.destinationConfig.tableAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   @ValueChooserModel(ColumnModeChooserValues.class)
   public ColumnMode newColumnsDefaultMode;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Missing Fields",
      description = "Uses a default value for missing fields instead of creating an error record. Uses the default value defined for the expected data type.",
      displayPosition = 20,
      group = "DATA_DEFAULTS"
   )
   public boolean ignoreMissingFields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Fields with Invalid Types",
      description = "Replaces data of an invalid data type instead of generating an error record. Uses the specified default value for the expected data type.",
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
      required = true,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Key Columns",
      description = "Key columns in the Google BigQuery table used to evaluate the merge condition",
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
      defaultValue = "",
      label = "Numeric Types Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 110,
      group = "DATA_DEFAULTS"
   )
   public String numberDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Float Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 115,
      group = "DATA_DEFAULTS"
   )
   public String floatDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Boolean Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 120,
      group = "DATA_DEFAULTS"
   )
   public String booleanDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Bytes Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 135,
      group = "DATA_DEFAULTS"
   )
   public String bytesDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Decimal Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 140,
      group = "DATA_DEFAULTS"
   )
   public String decimalDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Date Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 145,
      group = "DATA_DEFAULTS"
   )
   public String dateDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Datetime Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 150,
      group = "DATA_DEFAULTS"
   )
   public String dateTimeDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Time Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 155,
      group = "DATA_DEFAULTS"
   )
   public String timeDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Timestamp Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 160,
      group = "DATA_DEFAULTS"
   )
   public String timestampTzDefault;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "String Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 165,
      group = "DATA_DEFAULTS"
   )
   public String stringTypeDefault;
   private Map cdcKeyColumnsAllTables;
   private Set ignoreFieldsSet;

   public BigQueryDataConfigs() {
      this.fileFormat = BigQueryFileFormat.CSV;
      this.tableKeyBeans = new ArrayList();
   }

   public boolean isDataDriftEnabled() {
      return this.dataDriftEnabled;
   }

   public boolean isGenerateSchema() {
      return this.dataToSchemaGenerator == DataToSchemaGenerator.SDC;
   }

   public boolean isAlwaysCreateVarcharColumns() {
      return this.alwaysCreateStringColumns;
   }

   public ColumnMode getNewColumnsDefaultMode() {
      return this.newColumnsDefaultMode;
   }

   public Set getIgnoreFields() {
      if (this.ignoreFieldsSet == null) {
         this.ignoreFieldsSet = ImmutableSet.copyOf(Splitter.on(",").trimResults().split(this.ignoreFields));
      }

      return new HashSet(this.ignoreFieldsSet);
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

   public String getMissingValue(ColumnType columnType) {
      return BigQueryTypeHandler.getInstance().getDefaultValue(this, (BigQueryColumnType)columnType);
   }

   public String getInvalidValue(ColumnType columnType) {
      return BigQueryTypeHandler.getInstance().getDefaultValue(this, (BigQueryColumnType)columnType);
   }

   public boolean isIgnoreFieldsWithInvalidTypes() {
      return this.ignoreFieldsWithInvalidTypes;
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
            String keyBeanTable = tableKeyBean.getTable().toLowerCase();
            if (StringUtils.isEmpty(keyBeanTable)) {
               issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.tableKeyBeans", Errors.GOOGLE_BIGQUERY_10, new Object[0]));
            } else if (!EntityValidator.validate(keyBeanTable)) {
               issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.tableKeyBeans", Errors.GOOGLE_BIGQUERY_11, new Object[]{keyBeanTable}));
            } else {
               this.cdcKeyColumnsAllTables.put(keyBeanTable, tableKeyBean.getKeyColumns());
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

   public BigQueryCsvFileFormatConfig getCsvFileFormatConfig() {
      return this.csvFileFormatConfig;
   }

   public AvroFileFormatConfig getAvroFileFormatConfig() {
      return this.avroFileFormatConfig;
   }

   public ParquetFileFormatConfig getParquetFileFormatConfig() {
      return this.parquetFileFormatConfig;
   }

   public JsonFileFormatConfig getJsonFileFormatConfig() {
      return this.jsonFileFormatConfig;
   }

   public StringSerializableFileFormatConfig getStringSerializableFileFormatConfig() {
      return this.stringSerializableFileFormatConfig;
   }

   public boolean replicateDecimalValues() {
      return false;
   }
}
