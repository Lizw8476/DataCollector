package com.streamsets.pipeline.stage.teradata.destination.utils;

import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.net.URI;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class SqlUtils {
   private SqlUtils() {
   }

   public static String getHelpTableDdl(String database, String table, boolean upperCaseSchema) {
      return String.format("HELP TABLE %s.%s", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema));
   }

   public static String getTablePrimaryKeys(String database, String table, boolean upperCaseSchema) {
      return String.format("SELECT ColumnName FROM DBC.IndicesV WHERE IndexType='K' AND DatabaseName='%s' AND TableName='%s'", SqlSchemaUtils.getEntityName(database, upperCaseSchema), SqlSchemaUtils.getEntityName(table, upperCaseSchema));
   }

   public static String getCreateTableDdl(String database, String table, List columnDefs, Set primaryKeys, boolean createCdcColumn, boolean upperCaseSchema) {
      return String.format("CREATE MULTISET TABLE %s.%s (\n  %s\n)", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), getColumnsDefinitionDdl(columnDefs, primaryKeys, createCdcColumn, upperCaseSchema));
   }

   public static String getFastLoadInsertIntoDdl(String database, String table, String columnValues, boolean upperCaseSchema) {
      return String.format("INSERT INTO %s.%s VALUES (%s)", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), columnValues);
   }

   public static String getCreateForeignTableDdl(String database, String table, String externalAuthorizationDatabase, String externalAuthorizationName, List columnDefs, boolean createCdcColumn, String externalLocation, String fileFormatOptions, boolean upperCaseSchema) {
      return String.format("CREATE MULTISET FOREIGN TABLE %s.%s, EXTERNAL SECURITY %s.%s, MAP = TD_MAP1 (\n  %s\n) USING ( LOCATION ('%s') %s )", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(externalAuthorizationDatabase, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(externalAuthorizationName, upperCaseSchema), getColumnsDefinitionDdl(columnDefs, Collections.emptySet(), createCdcColumn, upperCaseSchema), externalLocation, fileFormatOptions);
   }

   public static String getInsertIntoTableDdl(String database, String table, String externalAuthorizationDatabase, String externalAuthorizationName, List columnDefs, boolean upperCaseSchema) {
      String columnDefinition = getColumnsNamesDdl(columnDefs, upperCaseSchema);
      return String.format("INSERT INTO %s.%s (\n  %s\n) SELECT \n  %s\n FROM %s.%s", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), columnDefinition, columnDefinition, SqlSchemaUtils.getQuotedEntityName(externalAuthorizationDatabase, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(externalAuthorizationName, upperCaseSchema));
   }

   public static String getDropTableDdl(String database, String table, boolean upperCaseSchema) {
      return String.format("DROP TABLE %s.%s", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema));
   }

   public static String getColumnsDefinitionDdl(List columnDefs, Set primaryKeys, boolean createCdcColumn, boolean upperCaseSchema) {
      StringBuilder columnsDefinitionDdl = new StringBuilder();
      Iterator iterator = columnDefs.iterator();
      if (createCdcColumn) {
         columnsDefinitionDdl.append(String.format("%s %s", SqlSchemaUtils.getQuotedEntityName("_CDC_OP_", upperCaseSchema), "INTEGER"));
         columnsDefinitionDdl.append(",\n  ");
      }

      while(iterator.hasNext()) {
         ColumnDef columnDef = (ColumnDef)iterator.next();
         columnsDefinitionDdl.append(String.format("%s %s", SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), upperCaseSchema), columnDef.getTypeAsString()));
         if (primaryKeys.contains(columnDef.getName())) {
            columnsDefinitionDdl.append(" NOT NULL");
         }

         if (iterator.hasNext()) {
            columnsDefinitionDdl.append(",\n  ");
         }
      }

      if (!primaryKeys.isEmpty()) {
         columnsDefinitionDdl.append(",\n  PRIMARY KEY (");
         columnsDefinitionDdl.append((String)primaryKeys.stream().map((key) -> {
            return SqlSchemaUtils.getQuotedEntityName(key, upperCaseSchema);
         }).collect(Collectors.joining(",")));
         columnsDefinitionDdl.append(")");
      }

      return columnsDefinitionDdl.toString();
   }

   public static String getColumnsNamesDdl(List columnDefs, boolean upperCaseSchema) {
      StringBuilder columnsDefinitionDdl = new StringBuilder();
      Iterator iterator = columnDefs.iterator();

      while(iterator.hasNext()) {
         ColumnDef columnDef = (ColumnDef)iterator.next();
         columnsDefinitionDdl.append(SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), upperCaseSchema));
         if (iterator.hasNext()) {
            columnsDefinitionDdl.append(",\n  ");
         }
      }

      return columnsDefinitionDdl.toString();
   }

   public static String getAddColumnAlterTableDdl(String database, String table, ColumnDef columnDef, boolean upperCaseSchema) {
      return String.format("ALTER TABLE %s.%s ADD %s %s", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), upperCaseSchema), columnDef.getTypeAsString());
   }

   public static String prepareFastLoadConnectionString(String connectionString, int sessions) {
      URI connection = URI.create(connectionString.substring(5));
      String prepared = "jdbc:teradata://" + connection.getHost();
      if (!connection.getPath().isEmpty() && !connection.getPath().equals("/")) {
         prepared = prepared + connection.getPath() + ",";
      } else {
         prepared = prepared + "/";
      }

      prepared = prepared + (sessions == 0 ? "" : String.format("SESSIONS=%s", sessions) + ",");
      prepared = prepared + "TYPE=FASTLOADCSV";
      return prepared;
   }
}
