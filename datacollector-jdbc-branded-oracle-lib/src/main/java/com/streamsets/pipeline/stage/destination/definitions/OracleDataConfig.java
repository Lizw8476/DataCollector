package com.streamsets.pipeline.stage.destination.definitions;

import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.config.Errors;
import com.streamsets.stage.config.TableKeyBean;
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

public class OracleDataConfig implements OracleDataConfigs {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Column Fields to Ignore",
      description = "Comma separated fields to ignore. Field names are case sensitive.",
      displayPosition = 20,
      group = "DATA"
   )
   public String ignoreFields;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Use Quoted Identifiers",
      description = "Indicates if table and column names should be enclosed in quotes. Tables and columns created as a result of data drift will also be enclosed in quotes. If this property is disabled all names default to the standard naming convention for Oracle.",
      displayPosition = 200,
      group = "JDBC"
   )
   public boolean useQuotedIdentifiers;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Enable Data Drift",
      description = "Creates new columns in existing tables when new fields appear in records",
      displayPosition = 210,
      group = "JDBC"
   )
   public boolean dataDriftEnabled;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Auto Create Table",
      description = "Creates new tables in the database as needed",
      displayPosition = 215,
      group = "JDBC",
      dependencies = {@Dependency(
   configName = "dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean tableAutoCreate;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Create New Columns as String",
      description = "Instead of inferring the data type from each field, create all new columns as String",
      displayPosition = 220,
      group = "JDBC",
      dependencies = {@Dependency(
   configName = "dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean alwaysCreateStringColumns;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Fields with Invalid Types",
      description = "Replaces data of an invalid data type instead of generating an error record. Uses the specified default value for the expected data type",
      displayPosition = 30,
      group = "DATA"
   )
   public boolean ignoreFieldsWithInvalidTypes;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Merge CDC Data",
      description = "Merges change data capture (CDC) data into tables. Select when processing CDC data using a CDC-like origin.",
      displayPosition = 50,
      group = "DATA"
   )
   public boolean cdcData;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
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
      displayMode = DisplayMode.BASIC,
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
   private Map cdcKeyColumnsAllTables;
   private Set ignoreFieldsSet;

   public boolean isDataDriftEnabled() {
      return this.dataDriftEnabled;
   }

   public boolean isTableAutoCreate() {
      return this.tableAutoCreate;
   }

   public boolean isAlwaysCreateVarcharColumns() {
      return this.alwaysCreateStringColumns;
   }

   public Set getIgnoreFields() {
      if (this.ignoreFieldsSet == null) {
         this.ignoreFieldsSet = ImmutableSet.copyOf(Splitter.on(",").trimResults().split(this.ignoreFields));
      }

      return new HashSet(this.ignoreFieldsSet);
   }

   public boolean isUpperCaseSchema() {
      return !this.useQuotedIdentifiers;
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
            String keyBeanTable = tableKeyBean.getTable();
            if (StringUtils.isEmpty(keyBeanTable)) {
               issues.add(context.createConfigIssue("DATA", "config.data.tableKeyBeans", Errors.JDBC_ORACLE_06, new Object[0]));
            } else if (!EntityValidator.validate(keyBeanTable)) {
               issues.add(context.createConfigIssue("DATA", "config.data.tableKeyBeans", Errors.JDBC_ORACLE_07, new Object[]{keyBeanTable}));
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

   public boolean replicateDecimalValues() {
      return false;
   }
}
