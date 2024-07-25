package com.streamsets.pipeline.stage.destination.utils;

import com.streamsets.pipeline.stage.destination.definitions.OracleBrandedColumnType;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class SqlUtils {
   private SqlUtils() {
   }

   public static String getHelpTableDdl(String table, String schema, boolean upperCaseSchema) {
      return String.format("SELECT * FROM ALL_TAB_COLUMNS WHERE TABLE_NAME = '%s' AND OWNER = '%s'", SqlSchemaUtils.getEntityName(table, upperCaseSchema), SqlSchemaUtils.getEntityName(schema, upperCaseSchema));
   }

   public static String getTablePrimaryKeys(String table, boolean upperCaseSchema) {
      return String.format("SELECT COLUMN_NAME FROM ALL_CONS_COLUMNS WHERE CONSTRAINT_NAME IN (SELECT CONSTRAINT_NAME FROM ALL_CONSTRAINTS WHERE TABLE_NAME = '%s' AND CONSTRAINT_TYPE = 'P')", SqlSchemaUtils.getEntityName(table, upperCaseSchema));
   }

   public static String getCreateTableDdl(String schema, String table, List columnDefs, Set primaryKeys, boolean upperCaseSchema) {
      return String.format("CREATE TABLE %s.%s (\n  %s\n)", SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), getColumnsDefinitionDdl(columnDefs, primaryKeys, upperCaseSchema));
   }

   public static String getColumnsDefinitionDdl(List columnDefs, Set primaryKeys, boolean upperCaseSchema) {
      StringBuilder columnsDefinitionDdl = new StringBuilder();
      Iterator iterator = columnDefs.iterator();

      while(iterator.hasNext()) {
         ColumnDef columnDef = (ColumnDef)iterator.next();
         columnsDefinitionDdl.append(String.format("%s %s %s", SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), upperCaseSchema), ((OracleBrandedColumnType)columnDef.getType()).oracleFieldName(), columnDef.getSize()));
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

   public static String getAddColumnAlterTableDdl(String schema, String table, ColumnDef columnDef, boolean upperCaseSchema) {
      return String.format("ALTER TABLE %s.%s ADD %s %s %s", SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), upperCaseSchema), ((OracleBrandedColumnType)columnDef.getType()).oracleFieldName(), columnDef.getSize());
   }
}
