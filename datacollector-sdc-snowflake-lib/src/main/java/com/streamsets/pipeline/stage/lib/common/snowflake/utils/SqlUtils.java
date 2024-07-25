package com.streamsets.pipeline.stage.lib.common.snowflake.utils;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SqlUtils {
   private static final Logger LOG = LoggerFactory.getLogger(SqlUtils.class);
   public static final String UNDERSCORE = "_";
   public static final String ESCAPED_UNDERSCORE = "\\_";

   private SqlUtils() {
   }

   public static String getColumnName(TableDef tableDef, ColumnDef columnDef) {
      return SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), tableDef.isCaseSensitive());
   }

   public static String getTableName(TableDef tableDef) {
      Preconditions.checkState(tableDef != null, "tableDef not set");
      return getQuotedFqName(tableDef, tableDef.getName());
   }

   public static String getFqName(TableDef tableDef, String name) {
      return String.format("%s.%s.%s", SqlSchemaUtils.getEntityName(tableDef.getDatabase(), tableDef.isCaseSensitive()), SqlSchemaUtils.getEntityName(tableDef.getSchema(), tableDef.isCaseSensitive()), SqlSchemaUtils.getEntityName(name, tableDef.isCaseSensitive()));
   }

   public static String getQuotedFqName(TableDef tableDef, String name) {
      return String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(tableDef.getDatabase(), tableDef.isCaseSensitive()), SqlSchemaUtils.getQuotedEntityName(tableDef.getSchema(), tableDef.isCaseSensitive()), SqlSchemaUtils.getQuotedEntityName(name, tableDef.isCaseSensitive()));
   }

   public static String getQuotedFqStageName(TableDef tableDef, SnowflakeConfigs snowflakeConfigs, StageLocation stageLocation) {
      return stageLocation.equals(StageLocation.INTERNAL) && snowflakeConfigs.getStage().equals("~") ? "~" : String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(snowflakeConfigs.getStageDatabase(), tableDef.isCaseSensitive()), SqlSchemaUtils.getQuotedEntityName(snowflakeConfigs.getStageSchema(), tableDef.isCaseSensitive()), SqlSchemaUtils.getQuotedEntityName(snowflakeConfigs.getStage(), tableDef.isCaseSensitive()));
   }

   public static String escapeUnderscores(String entity) {
      return entity.replace("_", "\\_");
   }

   public static String getCreateTableDdl(String database, String schema, String table, List columnDefs, Set primaryKeys, boolean upperCaseSchema) {
      return String.format("CREATE TABLE %s.%s.%s (\n  %s\n)", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), getColumnsDefinitionDdl(columnDefs, primaryKeys, upperCaseSchema));
   }

   public static String getColumnsDefinitionDdl(List columnDefs, Set primaryKeys, boolean upperCaseSchema) {
      StringBuilder columnsDefinitionDdl = new StringBuilder();
      Iterator iterator = columnDefs.iterator();

      while(iterator.hasNext()) {
         ColumnDef columnDef = (ColumnDef)iterator.next();
         columnsDefinitionDdl.append(String.format("%s %s", SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), upperCaseSchema), columnDef.getTypeAsString()));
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

   public static String getAddColumnAlterTableDdl(String database, String schema, String table, ColumnDef columnDef, boolean upperCaseSchema) {
      return String.format("ALTER TABLE %s.%s.%s ADD COLUMN %s %s", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(columnDef.getName(), upperCaseSchema), columnDef.getType());
   }

   public static String getDescTableDdl(String database, String schema, String table, boolean upperCaseSchema) {
      return String.format("DESC TABLE %s.%s.%s", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema));
   }

   public static String getDescViewDdl(String database, String schema, String view, boolean upperCaseSchema) {
      return String.format("DESC VIEW %s.%s.%s", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(view, upperCaseSchema));
   }

   public static String getAddPrimaryKeyAlterTableDdl(String database, String schema, String table, Set primaryKeys, boolean upperCaseSchema) {
      return String.format("ALTER TABLE %s.%s.%s ADD PRIMARY KEY (%s)", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), primaryKeys.stream().map((pk) -> {
         return SqlSchemaUtils.getQuotedEntityName(pk, upperCaseSchema);
      }).collect(Collectors.joining(",")));
   }

   public static String getDropPrimaryKeyAlterTableDdl(String database, String schema, String table, boolean upperCaseSchema) {
      return String.format("ALTER TABLE %s.%s.%s DROP PRIMARY KEY", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema));
   }

   public static String getDropNotNullAlterTableDdl(String database, String schema, String table, String column, boolean upperCaseSchema) {
      return String.format("ALTER TABLE %s.%s.%s ALTER %s DROP NOT NULL", SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(table, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(column, upperCaseSchema));
   }

   public static ConfigIssue checkEntity(Stage.Context context, String group, String configName, Connection connection, String ddlQuery) {
      try {
         Statement statement = connection.createStatement();

         try {
            statement.executeQuery(ddlQuery);
         } catch (Throwable var9) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (statement != null) {
            statement.close();
         }

         return null;
      } catch (SQLException var10) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_16, var10, new Object[]{ddlQuery, errorInformation}));
         return context.createConfigIssue(group, configName, Errors.SNOWFLAKE_16, new Object[]{ddlQuery, errorInformation});
      }
   }

   public static String getShowTablesDdl(String database, String schema, String pattern, boolean upperCaseSchema) {
      return String.format("SHOW TABLES LIKE %s IN %s.%s", SqlSchemaUtils.getSingleQuotedEntityName(pattern, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema));
   }

   public static String getShowViewsDdl(String database, String schema, String pattern, boolean upperCaseSchema) {
      return String.format("SHOW VIEWS LIKE %s IN %s.%s", SqlSchemaUtils.getSingleQuotedEntityName(pattern, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(database, upperCaseSchema), SqlSchemaUtils.getQuotedEntityName(schema, upperCaseSchema));
   }
}
