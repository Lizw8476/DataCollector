package com.streamsets.pipeline.stage.destination.snowflake;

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
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.PrimaryKeyInformationLocation;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.PrimaryKeyInformationLocationChooserValues;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeColumnType;
import com.streamsets.pipeline.stage.destination.snowflake.utils.TableUtils;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeBaseDataConfig;
import com.streamsets.stage.config.PrimaryKeyInformation;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeTargetDataConfig extends SnowflakeBaseDataConfig implements TargetDataConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeTargetDataConfig.class);
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Upper Case Schema & Field Names",
      description = "Indicates if column names should be converted to upper case. This affects columns created because of data drift. Field names that are used for column names are also converted to upper case",
      displayPosition = 112,
      group = "TABLE_DEFINITION"
   )
   public boolean upperCaseSchema;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      defaultValue = "/",
      label = "Row Field",
      description = "",
      displayPosition = 10,
      group = "DATA"
   )
   public String rowFieldPath;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Column Fields to Ignore",
      description = "Comma separated. Field names are always case sensitive",
      displayPosition = 20,
      group = "DATA"
   )
   public String ignoreFields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Data Drift Enabled",
      description = "Enables creating new columns in tables as needed",
      displayPosition = 120,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "^config.snowflake.usePipe",
   triggeredByValues = {"false"}
)}
   )
   public boolean dataDriftEnabled;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Create New Columns as VARCHAR",
      description = "Instead inferring the type from the new value create the SQL table column as a VARCHAR",
      displayPosition = 220,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean alwaysCreateVarcharColumns;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Replicate Decimal Columns",
      description = "Creates Decimal fields for decimal data based on the precision and scale of the data, instead of converting the data to Double",
      displayPosition = 230,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean replicateDecimalColumns;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Processing CDC Data (Use MERGE)",
      description = "Uses the Snowflake MERGE command to insert, update, upsert, and delete records",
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
   public List tableKeyBeans = new ArrayList();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Missing Fields",
      description = "Uses a default value for missing fields instead of creating an error record. Uses the default value defined for the expected data type",
      displayPosition = 90,
      group = "DATA_DEFAULTS"
   )
   public boolean ignoreMissingFields;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Fields with Invalid Types",
      description = "Replaces data of an invalid data type instead of generating an error record. Uses the specified default value for the expected data type",
      displayPosition = 100,
      group = "DATA_DEFAULTS"
   )
   public boolean ignoreFieldsWithInvalidTypes;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "BOOLEAN Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 110,
      group = "DATA_DEFAULTS"
   )
   public String booleanDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "CHAR Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 120,
      group = "DATA_DEFAULTS"
   )
   public String charDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "NUMBER Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 130,
      group = "DATA_DEFAULTS"
   )
   public String numberDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "DOUBLE Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 140,
      group = "DATA_DEFAULTS"
   )
   public String doubleDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "DATE Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 150,
      group = "DATA_DEFAULTS"
   )
   public String dateDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "TIMESTAMPNTZ Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 160,
      group = "DATA_DEFAULTS"
   )
   public String timestampNtzDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "TIMESTAMPTZ Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 170,
      group = "DATA_DEFAULTS"
   )
   public String timestampTzDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "TIME Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 180,
      group = "DATA_DEFAULTS"
   )
   public String timeDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "VARCHAR Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 190,
      group = "DATA_DEFAULTS"
   )
   public String varcharDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "BINARY Default",
      description = "Used for missing, ignored and invalid fields. It must be an Hexadecimal value without the '0X' prefix",
      displayPosition = 200,
      group = "DATA_DEFAULTS"
   )
   public String binaryDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "VARIANT Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 210,
      group = "DATA_DEFAULTS"
   )
   public String variantDefault;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "ARRAY Default",
      description = "Used for missing, ignored and invalid fields",
      displayPosition = 220,
      group = "DATA_DEFAULTS"
   )
   public String arrayDefault;
   private Map cdcKeyColumnsAllTables;
   private Set ignoreFieldsSet;

   public boolean isDataDriftEnabled() {
      return this.dataDriftEnabled;
   }

   public boolean isAlwaysCreateVarcharColumns() {
      return this.alwaysCreateVarcharColumns;
   }

   public Set getIgnoreFields() {
      if (this.ignoreFieldsSet == null) {
         this.ignoreFieldsSet = ImmutableSet.copyOf(Splitter.on(",").trimResults().split(this.ignoreFields));
      }

      return this.ignoreFieldsSet;
   }

   public boolean isUpperCaseSchema() {
      return this.upperCaseSchema;
   }

   public String getRowFieldPath() {
      return this.rowFieldPath;
   }

   public boolean isIgnoreMissingFields() {
      return this.ignoreMissingFields;
   }

   String getDefaultValue(SnowflakeColumnType columnType) {
      Preconditions.checkNotNull(columnType, "columnType cannot be NULL");
      switch (columnType) {
         case ARRAY:
            return this.arrayDefault;
         case BOOLEAN:
            return this.booleanDefault;
         case CHAR:
            return this.charDefault;
         case NUMBER:
            return this.numberDefault;
         case FLOAT:
         case DOUBLE:
            return this.doubleDefault;
         case DATE:
            return this.dateDefault;
         case TIMESTAMP_NTZ:
            return this.timestampNtzDefault;
         case TIME:
            return this.timeDefault;
         case VARCHAR:
            return this.varcharDefault;
         case BINARY:
            return this.binaryDefault;
         case VARIANT:
            return this.variantDefault;
         case TIMESTAMP_TZ:
            return this.timestampTzDefault;
         default:
            throw new IllegalArgumentException(String.format("Unexpected columnType '%s'", columnType));
      }
   }

   public String getMissingValue(ColumnType columnType) {
      return this.getDefaultValue((SnowflakeColumnType)columnType);
   }

   public boolean isIgnoreFieldsWithInvalidTypes() {
      return this.ignoreFieldsWithInvalidTypes;
   }

   public String getInvalidValue(ColumnType columnType) {
      return this.getDefaultValue((SnowflakeColumnType)columnType);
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
      return table != null && !table.isEmpty() ? (List)this.cdcKeyColumnsAllTables.get(table) : null;
   }

   public List getPKInformation(Stage.Context context, DataSource dataSource) {
      List issues = new ArrayList();
      this.cdcKeyColumnsAllTables = new HashMap();
      if (!this.isPKMetadataFromJdbcHeader()) {
         String keyBeanTable;
         if (this.pkLocation.equals(PrimaryKeyInformationLocation.SNOWFLAKE)) {
            List listOfPKs = new ArrayList();

            try {
               Connection connection = dataSource.getConnection();

               try {
                  Statement statement = connection.createStatement();

                  try {
                     String query = String.format("show primary keys in schema %s.%s;", SqlSchemaUtils.getQuotedEntityName(connection.getCatalog(), this.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(connection.getSchema(), this.isUpperCaseSchema()));
                     LOG.debug("Executing query to retrieve primary keys information: {}", query);
                     ResultSet resultSet = statement.executeQuery(query);

                     try {
                        while(resultSet.next()) {
                           PrimaryKeyInformation primaryKeyInformation = new PrimaryKeyInformation(resultSet.getString("table_name"), resultSet.getString("column_name"), resultSet.getString("key_sequence"));
                           listOfPKs.add(primaryKeyInformation);
                        }

                        List orderedListOfPKs = (List)listOfPKs.stream().sorted(Comparator.comparing(PrimaryKeyInformation::getTableName).thenComparing(PrimaryKeyInformation::getKeySequence)).collect(Collectors.toList());
                        orderedListOfPKs.forEach((entry) -> {
                           ((List)this.cdcKeyColumnsAllTables.computeIfAbsent(entry.getTableName(), (k) -> {
                              return new ArrayList();
                           })).add(entry.getColumnName());
                        });
                     } catch (Throwable var14) {
                        if (resultSet != null) {
                           try {
                              resultSet.close();
                           } catch (Throwable var13) {
                              var14.addSuppressed(var13);
                           }
                        }

                        throw var14;
                     }

                     if (resultSet != null) {
                        resultSet.close();
                     }
                  } catch (Throwable var15) {
                     if (statement != null) {
                        try {
                           statement.close();
                        } catch (Throwable var12) {
                           var15.addSuppressed(var12);
                        }
                     }

                     throw var15;
                  }

                  if (statement != null) {
                     statement.close();
                  }
               } catch (Throwable var16) {
                  if (connection != null) {
                     try {
                        connection.close();
                     } catch (Throwable var11) {
                        var16.addSuppressed(var11);
                     }
                  }

                  throw var16;
               }

               if (connection != null) {
                  connection.close();
               }
            } catch (SQLException var17) {
               keyBeanTable = ErrorInformationRetriever.retrieveErrorCause(var17);
               LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_17, var17, new Object[]{keyBeanTable}));
               issues.add(context.createConfigIssue("TABLE_DEFINITION", null, Errors.SNOWFLAKE_17, new Object[]{keyBeanTable}));
            }
         } else {
            for(int i = 0; i < this.tableKeyBeans.size() && issues.isEmpty(); ++i) {
               TableKeyBean tableKeyBean = (TableKeyBean)this.tableKeyBeans.get(i);
               keyBeanTable = tableKeyBean.getTable();
               if (keyBeanTable != null && !keyBeanTable.isEmpty()) {
                  if (!TableUtils.isTableNameValid(keyBeanTable)) {
                     issues.add(context.createConfigIssue("DATA", "config.data.tableKeyBeans", Errors.SNOWFLAKE_58, new Object[]{keyBeanTable}));
                  } else {
                     this.cdcKeyColumnsAllTables.put(keyBeanTable, tableKeyBean.getKeyColumns());
                  }
               } else {
                  issues.add(context.createConfigIssue("DATA", "config.data.tableKeyBeans", Errors.SNOWFLAKE_57, new Object[0]));
               }
            }
         }

         if (!issues.isEmpty()) {
            this.cdcKeyColumnsAllTables = null;
         }
      }

      return issues;
   }

   public boolean replicateDecimalValues() {
      return this.replicateDecimalColumns;
   }

   public void destroy() {
   }
}
