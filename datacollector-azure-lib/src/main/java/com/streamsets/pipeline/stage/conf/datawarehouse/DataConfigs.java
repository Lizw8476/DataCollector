package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.google.common.base.Preconditions;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.PrimaryKeyInformationLocation;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.PrimaryKeyInformationLocationChooserValues;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.splitter.TableUtils;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.ColumnType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.apache.commons.lang3.StringUtils;

public class DataConfigs {
   private static final Character COMMA = ',';
   private static final Character SINGLE_QUOTE = '\'';
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      defaultValue = "/",
      label = "Row Field",
      description = "Map or list-map field to use as the basis for the generated row",
      displayPosition = 10,
      group = "DATA"
   )
   public String rowFieldPath;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Column Fields to Ignore",
      description = "Comma separated fields to ignore",
      displayPosition = 20,
      group = "DATA"
   )
   public String ignoreFields = "";
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Merge CDC Data",
      description = "Merges change data capture (CDC) data into tables. Select when processing CDC data from a CDC-enabled origin.",
      displayPosition = 30,
      group = "DATA"
   )
   public boolean cdcData = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "HEADER",
      label = "Primary Key Location",
      displayPosition = 35,
      group = "DATA",
      dependencies = {@Dependency(
   configName = "cdcData",
   triggeredByValues = {"true"}
)}
   )
   @ValueChooserModel(PrimaryKeyInformationLocationChooserValues.class)
   public PrimaryKeyInformationLocation pkLocation;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Key Columns",
      description = "Key columns in the Azure Synapse SQL table used to evaluate the merge condition",
      displayPosition = 40,
      group = "DATA",
      dependencies = {@Dependency(
   configName = "pkLocation",
   triggeredByValues = {"TABLE"}
)}
   )
   @ListBeanModel
   public List tableKeyBeans = new ArrayList();
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Null Value",
      description = "Characters to use to represent null values.",
      displayPosition = 50,
      group = "DATA"
   )
   public String nullValue;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      defaultValue = "500",
      label = "BINARY Size",
      description = "Default size used for BINARY datatype in new and intermediate tables",
      displayPosition = 5,
      group = "DATA_TYPES"
   )
   public int binarySize;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      defaultValue = "500",
      label = "VARBINARY Size",
      description = "Default size used for VARBINARY datatype in new and intermediate tables",
      displayPosition = 10,
      group = "DATA_TYPES"
   )
   public int varBinarySize;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      defaultValue = "30",
      label = "NCHAR Size",
      description = "Default size used for NCHAR datatype in new and intermediate tables",
      displayPosition = 15,
      group = "DATA_TYPES"
   )
   public int ncharSize;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      defaultValue = "8000",
      label = "VARCHAR Size",
      description = "Default size used for VARCHAR datatype in new and intermediate tables",
      displayPosition = 20,
      group = "DATA_TYPES"
   )
   public int varcharSize;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      defaultValue = "128",
      label = "NVARCHAR Size",
      description = "Default size used for NVARCHAR datatype in new and intermediate tables",
      displayPosition = 25,
      group = "DATA_TYPES"
   )
   public int nvarcharSize;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      defaultValue = "53",
      label = "FLOAT Size",
      description = "Default size used for FLOAT datatype in new and intermediate tables",
      displayPosition = 30,
      group = "DATA_TYPES"
   )
   public int floatSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "BIT Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 35,
      group = "DATA_TYPES"
   )
   public String booleanDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "NUMERIC Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 40,
      group = "DATA_TYPES"
   )
   public String numberDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "DATE Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 45,
      group = "DATA_TYPES"
   )
   public String dateDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "TIME Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 50,
      group = "DATA_TYPES"
   )
   public String timeDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "DATETIME Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 55,
      group = "DATA_TYPES"
   )
   public String dateTimeDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "VARCHAR Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 60,
      group = "DATA_TYPES"
   )
   public String varcharDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "BINARY Default",
      description = "Used for missing, ignored and invalid fields. It must be an Hexadecimal value without the '0X' prefix",
      displayPosition = 65,
      group = "DATA_TYPES"
   )
   public String binaryDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Replace Newlines",
      description = "Replaces newline characters in string fields with the specified replacement character",
      displayPosition = 300,
      group = "DATA"
   )
   public boolean replaceNewLines;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "New Line Replacement Character",
      description = "Character to use to replace newline characters",
      displayPosition = 310,
      group = "DATA",
      dependencies = {@Dependency(
   configName = "replaceNewLines",
   triggeredByValues = {"true"}
)}
   )
   public String newLineReplacement;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Trim Spaces",
      description = "Trims leading and trailing spaces from field data",
      displayPosition = 350,
      group = "DATA"
   )
   public boolean trimSpaces;
   private Map cdcKeyColumnsAllTables;
   private Set ignoreFieldsSet;

   public boolean isReplaceNewLines() {
      return this.replaceNewLines;
   }

   public boolean isTrimSpaces() {
      return this.trimSpaces;
   }

   public String getNullValue() {
      return this.nullValue;
   }

   public String getNewLineReplacement() {
      return this.newLineReplacement;
   }

   public String getRowFieldPath() {
      return this.rowFieldPath;
   }

   public Character getColumnSeparator() {
      return COMMA;
   }

   public Character getQuoteChar() {
      return SINGLE_QUOTE;
   }

   public boolean isCdcData() {
      return this.cdcData;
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

   public Map getCdcKeyColumnsAllTables() {
      return this.cdcKeyColumnsAllTables;
   }

   public List getPrimaryKeyColumns(String table) {
      return table != null && !table.isEmpty() ? (List)this.cdcKeyColumnsAllTables.get(table) : Collections.emptyList();
   }

   private String getDefaultValue(ColumnType columnType) {
      Preconditions.checkNotNull(columnType, "columnType cannot be NULL");
      switch (columnType) {
         case BIT:
            return this.booleanDefault;
         case BINARY:
         case IMAGE:
         case VARBINARY:
            return this.binaryDefault;
         case CHAR:
         case DATETIMEOFFSET:
         case NCHAR:
         case NTEXT:
         case NVARCHAR:
         case TEXT:
         case VARCHAR:
         case XML:
            return this.varcharDefault;
         case DATE:
            return this.dateDefault;
         case DATETIME:
         case DATETIME2:
         case SMALLDATETIME:
            return this.dateTimeDefault;
         case NUMERIC:
         case DECIMAL:
         case MONEY:
         case SMALLMONEY:
         case FLOAT:
         case REAL:
         case INT:
         case BIGINT:
         case SMALLINT:
         case TINYINT:
            return this.numberDefault;
         case TIME:
            return this.timeDefault;
         default:
            throw new IllegalArgumentException(String.format("Unexpected columnType '%s'", columnType));
      }
   }

   public String getMissingValue(ColumnType columnType) {
      return this.getDefaultValue(columnType);
   }

   public String getInvalidValue(ColumnType columnType) {
      return this.getDefaultValue(columnType);
   }

   public Set getIgnoreFields(boolean caseInsensitive) {
      if (this.ignoreFieldsSet == null) {
         this.ignoreFields = caseInsensitive ? this.ignoreFields.toUpperCase() : this.ignoreFields;
         this.ignoreFieldsSet = ImmutableSet.copyOf(Splitter.on(",").trimResults().split(this.ignoreFields));
      }

      return this.ignoreFieldsSet;
   }

   public List getPKInformation(Stage.Context context) {
      List issues = new ArrayList();
      this.cdcKeyColumnsAllTables = new TreeMap(String.CASE_INSENSITIVE_ORDER);
      if (!this.isPKMetadataFromJdbcHeader()) {
         Iterator var3 = this.tableKeyBeans.iterator();

         while(var3.hasNext()) {
            TableKeyBean tableKeyBean = (TableKeyBean)var3.next();
            String keyBeanTable = tableKeyBean.getTable().toLowerCase();
            if (StringUtils.isEmpty(keyBeanTable)) {
               issues.add(context.createConfigIssue("DATA", "config.dataConfigs.tableKeyBeans", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_18, new Object[0]));
            } else if (!TableUtils.isTableNameValid(keyBeanTable)) {
               issues.add(context.createConfigIssue("DATA", "config.dataConfigs.tableKeyBeans", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_19, new Object[]{keyBeanTable}));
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
}
