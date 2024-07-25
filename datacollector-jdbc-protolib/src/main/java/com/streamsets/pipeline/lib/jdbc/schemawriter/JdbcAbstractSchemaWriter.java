package com.streamsets.pipeline.lib.jdbc.schemawriter;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcTypeInfo;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.ColumnDescription;
import com.zaxxer.hikari.HikariDataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class JdbcAbstractSchemaWriter implements JdbcSchemaWriter {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcAbstractSchemaWriter.class);
   private static final String PRECISION = "precision";
   private static final String SCALE = "scale";
   protected static final String CREATE_TABLE = "CREATE TABLE";
   protected static final String ALTER_TABLE = "ALTER TABLE";
   private final HikariDataSource dataSource;
   private final Map constraints;

   JdbcAbstractSchemaWriter(HikariDataSource dataSource) {
      this.dataSource = dataSource;
      this.constraints = new LinkedHashMap();
   }

   private void executeStatement(String sqlString) throws JdbcStageCheckedException {
      try {
         Connection connection = this.dataSource.getConnection();

         try {
            Statement statement = connection.createStatement();

            try {
               LOG.debug("Executing statement '{}'", sqlString);
               statement.execute(sqlString);
               connection.commit();
            } catch (Throwable var8) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var9) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var6) {
                  var9.addSuppressed(var6);
               }
            }

            throw var9;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (SQLException var10) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_02, var10, new Object[]{sqlString, errorInformation}));
         throw new JdbcStageCheckedException(JdbcErrors.JDBC_02, new Object[]{sqlString, errorInformation, var10});
      }
   }

   public void createTable(String schema, String tableName, LinkedHashMap recordStructure) throws JdbcStageCheckedException {
      this.executeStatement(this.makeCreateTableSqlString(schema, tableName, recordStructure));
   }

   public void alterTable(String schema, String tableName, LinkedHashMap columnDiff) throws JdbcStageCheckedException {
      this.executeStatement(this.makeAlterTableSqlString(schema, tableName, columnDiff));
   }

   protected String makeCreateTableSqlString(String schema, String tableName, LinkedHashMap recordStructure) {
      LinkedList sqlStrings = new LinkedList();
      sqlStrings.add("CREATE TABLE");
      sqlStrings.add(this.composeSchemaAndTableNameSqlString(schema, tableName) + "(\n");
      sqlStrings.add(this.composeCreateColumnsSqlString(recordStructure));
      sqlStrings.add("\n);");
      return String.join(" ", sqlStrings);
   }

   protected String makeAlterTableSqlString(String schema, String tableName, LinkedHashMap columnDiff) {
      LinkedList sqlStrings = new LinkedList();
      sqlStrings.add("ALTER TABLE");
      sqlStrings.add(this.composeSchemaAndTableNameSqlString(schema, tableName) + "\n");
      sqlStrings.add(this.composeAlterColumnsSqlString(columnDiff));
      sqlStrings.add(";");
      return String.join(" ", sqlStrings);
   }

   private String composeSchemaAndTableNameSqlString(String schema, String tableName) {
      String schemaString = "";
      String tableSchema = schema == null ? this.getDefaultSchema() : schema;
      if (tableSchema != null) {
         schemaString = '"' + tableSchema + "\".";
      }

      return schemaString + '"' + tableName + '"';
   }

   private String composeCreateColumnsSqlString(LinkedHashMap recordStructure) {
      LinkedList columns = new LinkedList();

      LinkedList column;
      for(Iterator var3 = recordStructure.entrySet().iterator(); var3.hasNext(); columns.add(String.join(" ", column))) {
         Map.Entry entry = (Map.Entry)var3.next();
         column = new LinkedList();
         column.add('"' + (String)entry.getKey() + '"');
         column.add(((JdbcTypeInfo)entry.getValue()).toString());
         if (this.getConstraints().get(entry.getKey()) != null && !((ColumnDescription)this.getConstraints().get(entry.getKey())).isNullable()) {
            column.add("NOT NULL");
         }
      }

      String primaryKeysSqlString = this.composePrimaryKeysSqlString(recordStructure);
      if (primaryKeysSqlString != null) {
         columns.add(primaryKeysSqlString);
      }

      return String.join(",\n ", columns);
   }

   private String composePrimaryKeysSqlString(LinkedHashMap recordStructure) {
      String primaryKeysSqlString = null;
      LinkedList primaryKeys = new LinkedList();
      Iterator var4 = recordStructure.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         if (this.getConstraints().get(entry.getKey()) != null && ((ColumnDescription)this.getConstraints().get(entry.getKey())).isPrimaryKey()) {
            primaryKeys.add((String)entry.getKey());
         }
      }

      if (primaryKeys.size() > 0) {
         primaryKeysSqlString = "PRIMARY KEY (" + String.join(", ", primaryKeys) + ")";
      }

      return primaryKeysSqlString;
   }

   private String composeAlterColumnsSqlString(LinkedHashMap columnDiff) {
      LinkedList columns = new LinkedList();
      Iterator var3 = columnDiff.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         LinkedList column = new LinkedList();
         column.add("ADD COLUMN");
         column.add('"' + (String)entry.getKey() + '"');
         column.add(((JdbcTypeInfo)entry.getValue()).toString());
         columns.add(String.join(" ", column));
      }

      return String.join(",\n ", columns);
   }

   public void validateScaleAndPrecision(String fieldName, Field field, int precision, int scale) throws JdbcStageCheckedException {
      if (precision <= this.getMaxPrecision() && precision >= 1) {
         if (scale <= this.getMaxScale() && scale >= 0) {
            if (scale > precision) {
               LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_306, new Object[]{scale, fieldName, precision}));
               throw new JdbcStageCheckedException(JdbcErrors.JDBC_306, new Object[]{scale, fieldName, precision});
            } else {
               BigDecimal value = field.getValueAsDecimal();
               if (value != null) {
                  if (value.scale() > scale) {
                     LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_307, new Object[]{value, fieldName, "scale", value.scale(), scale}));
                     throw new JdbcStageCheckedException(JdbcErrors.JDBC_307, new Object[]{value, fieldName, "scale", value.scale(), scale});
                  }

                  if (value.precision() > precision) {
                     LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_307, new Object[]{value, fieldName, "precision", value.precision(), precision}));
                     throw new JdbcStageCheckedException(JdbcErrors.JDBC_307, new Object[]{value, fieldName, "precision", value.precision(), precision});
                  }
               }

            }
         } else {
            LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_305, new Object[]{scale, "scale", fieldName, 0, this.getMaxScale()}));
            throw new JdbcStageCheckedException(JdbcErrors.JDBC_305, new Object[]{scale, "scale", fieldName, 0, this.getMaxScale()});
         }
      } else {
         LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_305, new Object[]{precision, "precision", fieldName, 1, this.getMaxPrecision()}));
         throw new JdbcStageCheckedException(JdbcErrors.JDBC_305, new Object[]{precision, "precision", fieldName, 1, this.getMaxPrecision()});
      }
   }

   protected abstract int getMaxScale();

   protected abstract int getMaxPrecision();

   public String getDefaultSchema() {
      return null;
   }

   public Map getConstraints() {
      return this.constraints;
   }
}
