package com.streamsets.pipeline.stage.teradata.destination.definitions;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.teradata.destination.Errors;
import com.streamsets.pipeline.stage.teradata.destination.utils.SqlUtils;
import com.streamsets.pipeline.stage.teradata.destination.utils.TeradataTypeHandler;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTableDefStore implements TableDefStore {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTableDefStore.class);
   private final DataSourceOperator dataSourceOperator;
   private final String database;
   private final boolean upperCaseSchema;
   private final boolean autoCreate;
   private final boolean driftEnabled;

   public static Builder builder() {
      return new Builder();
   }

   public JdbcTableDefStore(DataSourceOperator dataSourceOperator, String database, boolean autoCreate, boolean driftEnabled, boolean upperCaseSchema) {
      this.dataSourceOperator = dataSourceOperator;
      this.database = SqlSchemaUtils.getEntityName(database, upperCaseSchema);
      this.autoCreate = autoCreate;
      this.driftEnabled = driftEnabled;
      this.upperCaseSchema = upperCaseSchema;
   }

   public boolean upperCaseSchema() {
      return this.upperCaseSchema;
   }

   public String getDatabase() {
      return this.database;
   }

   public String getSchema() {
      return "";
   }

   public TableDef get(String table) throws StageException {
      try {
         ResultSet columnsResultSet = this.dataSourceOperator.query(SqlUtils.getHelpTableDdl(this.database, table, this.upperCaseSchema)).retry(false).executeQuery();

         TableDef var14;
         try {
            ResultSet pksResultSet = this.dataSourceOperator.query(SqlUtils.getTablePrimaryKeys(this.database, table, this.upperCaseSchema)).retry(false).executeQuery();

            try {
               List columns = new ArrayList();

               while(columnsResultSet.next()) {
                  ColumnDef column = (new ColumnDefImpl()).setName(columnsResultSet.getString("Column Name").trim());
                  String type = columnsResultSet.getString("Type").trim();
                  TeradataColumnType columnType = TeradataColumnType.parse(StringUtils.upperCase(type));
                  if (columnType == null) {
                     throw new StageException(Errors.TERADATA_13, new Object[]{table, column.getName(), type});
                  }

                  column.setType(columnType);
                  column.setTypeAsString(TeradataTypeHandler.getInstance().getDdlType(columnType, columnsResultSet));
                  columns.add(column);
               }

               List primaryKeyColumns = new ArrayList();

               while(pksResultSet.next()) {
                  primaryKeyColumns.add(pksResultSet.getString("ColumnName"));
               }

               var14 = (new TableDefImpl()).setDatabase(this.getDatabase()).setName(table).setUpperCaseSchema(this.upperCaseSchema).setColumns(columns).setPrimaryKeyColumns(primaryKeyColumns).setExists(!columns.isEmpty());
            } catch (Throwable var10) {
               if (pksResultSet != null) {
                  try {
                     pksResultSet.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (pksResultSet != null) {
               pksResultSet.close();
            }
         } catch (Throwable var11) {
            if (columnsResultSet != null) {
               try {
                  columnsResultSet.close();
               } catch (Throwable var8) {
                  var11.addSuppressed(var8);
               }
            }

            throw var11;
         }

         if (columnsResultSet != null) {
            columnsResultSet.close();
         }

         return var14;
      } catch (SQLException var12) {
         if (var12.getErrorCode() == 3807 && this.autoCreate) {
            return (new TableDefImpl()).setDatabase(this.getDatabase()).setName(table).setUpperCaseSchema(this.upperCaseSchema).setColumns(Collections.emptyList()).setPrimaryKeyColumns(Collections.emptyList()).setExists(false);
         } else {
            throw new StageException(Errors.TERADATA_12, new Object[]{var12});
         }
      }
   }

   public TableDef queryDriftChanges(TableDef tableDef, DriftDetector.DriftResult result) throws StageException {
      String tableEntity = SqlSchemaUtils.getEntityName(tableDef.getName(), this.upperCaseSchema);
      List columnDefs = result.getNewColumns();
      if (!columnDefs.isEmpty()) {
         LOG.debug("Table '{}.{}', with new columns {}", new Object[]{this.getDatabase(), tableEntity, columnDefs});

         try {
            boolean isTableCreated = false;
            if (this.autoCreate && !columnDefs.isEmpty() && !tableDef.exists()) {
               Set primaryKeyColumns = result.getPrimaryKeyColumnsDrift(new HashSet(tableDef.getPrimaryKeyColumns()));
               isTableCreated = this.createTable(tableEntity, columnDefs, primaryKeyColumns);
               tableDef.setExists(true);
            }

            if (!isTableCreated && tableDef.exists() && !columnDefs.isEmpty() && this.driftEnabled) {
               this.addColumns(tableEntity, tableDef, columnDefs);
            }
         } catch (SQLException var7) {
            throw new StageException(Errors.TERADATA_12, new Object[]{var7});
         }
      }

      return this.get(tableEntity);
   }

   private boolean createTable(String tableEntity, List columnDefs, Set primaryKeys) throws SQLException {
      AtomicBoolean created = new AtomicBoolean(true);
      LOG.debug("Creating table '{}.{}'", this.getDatabase(), tableEntity);

      try {
         this.dataSourceOperator.query(SqlUtils.getCreateTableDdl(this.getDatabase(), tableEntity, columnDefs, primaryKeys, false, this.upperCaseSchema)).ignoreException((ex) -> {
            created.set(false);
            return ex.getErrorCode() == 3803;
         }).execute();
         LOG.debug("Table '{}.{}' auto created", this.getDatabase(), tableEntity);
      } catch (SQLException var6) {
         throw new SQLException(String.format("Error creating table: '%s.%s'", this.getDatabase(), tableEntity), var6);
      }

      return created.get();
   }

   private void addColumns(String tableEntity, TableDef tableDef, List columnDefs) throws SQLException {
      LOG.debug("Table '{}.{}', adding the following columns {}", new Object[]{this.getDatabase(), tableEntity, columnDefs});
      Set currentColumns = ImmutableSet.copyOf(tableDef.getColumnNames());
      Iterator var5 = columnDefs.iterator();

      while(var5.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var5.next();
         if (!currentColumns.contains(columnDef.getName())) {
            try {
               this.dataSourceOperator.query(SqlUtils.getAddColumnAlterTableDdl(this.getDatabase(), tableEntity, columnDef, this.upperCaseSchema)).execute();
            } catch (SQLException var8) {
               throw new SQLException(String.format("Error when adding column: Table '%s.%s' Column '%s'", this.getDatabase(), tableEntity, columnDef.getName()), var8);
            }

            LOG.debug("Table '{}.{}' column {} added", new Object[]{this.getDatabase(), tableEntity, columnDef.getName()});
         }
      }

   }

   public static class Builder {
      private DataSourceOperator dataSourceOperator;
      private String database;
      private boolean autoCreate;
      private boolean driftEnabled;
      private boolean upperCaseSchema;

      public Builder setDataSourceOperator(DataSourceOperator dataSourceOperator) {
         this.dataSourceOperator = dataSourceOperator;
         return this;
      }

      public Builder setDatabase(String database) {
         this.database = database;
         return this;
      }

      public Builder setAutoCreate(boolean autoCreate) {
         this.autoCreate = autoCreate;
         return this;
      }

      public Builder setDataDriftEnabled(boolean driftEnabled) {
         this.driftEnabled = driftEnabled;
         return this;
      }

      public Builder setUpperCaseSchema(boolean upperCaseSchema) {
         this.upperCaseSchema = upperCaseSchema;
         return this;
      }

      public TableDefStore build() {
         Preconditions.checkState(this.dataSourceOperator != null, "dataSource cannot be NULL");
         Preconditions.checkState(this.database != null, "database cannot be NULL");
         return new JdbcTableDefStore(this.dataSourceOperator, this.database, this.autoCreate, this.driftEnabled, this.upperCaseSchema);
      }
   }
}
