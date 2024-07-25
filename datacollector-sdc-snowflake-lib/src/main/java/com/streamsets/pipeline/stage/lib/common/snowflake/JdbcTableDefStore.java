package com.streamsets.pipeline.stage.lib.common.snowflake;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTableDefStore extends JdbcBaseDefStore {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTableDefStore.class);
   private final boolean driftEnabled;

   public static Builder builder() {
      return new Builder();
   }

   public JdbcTableDefStore(DataSourceOperator dataSourceOperator, String database, String schema, boolean autoCreate, boolean driftEnabled, boolean upperCaseSchema) {
      super(dataSourceOperator, database, schema, autoCreate, upperCaseSchema);
      this.driftEnabled = driftEnabled;
   }

   protected String getDescDdl(String database, String schema, String table) {
      return SqlUtils.getDescTableDdl(database, schema, table, this.upperCaseSchema);
   }

   public boolean upperCaseSchema() {
      return this.upperCaseSchema;
   }

   public TableDef queryDriftChanges(TableDef tableDef, DriftDetector.DriftResult result) throws StageException {
      String tableEntity = SqlSchemaUtils.getEntityName(tableDef.getName(), this.upperCaseSchema);
      List columnDefs = result.getNewColumns();
      Set primaryKeyColumns = result.getPrimaryKeyColumnsDrift(new HashSet(tableDef.getPrimaryKeyColumns()));
      if (!columnDefs.isEmpty() || !primaryKeyColumns.isEmpty()) {
         LOG.debug("Table '{}.{}.{}', with new columns {}", new Object[]{this.getDatabase(), this.getSchema(), tableEntity, columnDefs});
         boolean isTableCreated = false;

         String errorInformation;
         try {
            if (this.autoCreate && !columnDefs.isEmpty() && !tableDef.exists()) {
               isTableCreated = this.createTable(tableEntity, columnDefs, primaryKeyColumns);
               tableDef.setExists(true);
            }
         } catch (SQLException var10) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var10);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_91, var10, new Object[]{tableEntity, errorInformation}));
            throw new StageException(Errors.SNOWFLAKE_91, new Object[]{tableEntity, errorInformation, var10});
         }

         try {
            if (!isTableCreated && tableDef.exists() && !columnDefs.isEmpty() && this.driftEnabled) {
               this.addColumns(tableEntity, tableDef, columnDefs);
            }
         } catch (SQLException var11) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_92, var11, new Object[]{tableDef.getName(), errorInformation}));
            throw new StageException(Errors.SNOWFLAKE_92, new Object[]{tableDef.getName(), errorInformation, var11});
         }

         try {
            if (!isTableCreated && tableDef.exists() && !primaryKeyColumns.isEmpty() && this.driftEnabled) {
               this.addPrimaryKey(tableEntity, tableDef, primaryKeyColumns);
            }
         } catch (SQLException var9) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_93, var9, new Object[]{tableDef.getName(), errorInformation}));
            throw new StageException(Errors.SNOWFLAKE_93, new Object[]{tableDef.getName(), errorInformation, var9});
         }
      }

      return this.get(tableEntity);
   }

   private boolean createTable(String tableEntity, List columnDefs, Set primaryKeys) throws SQLException {
      AtomicBoolean created = new AtomicBoolean(true);
      LOG.debug("Creating table '{}.{}.{}'", new Object[]{this.getDatabase(), this.getSchema(), tableEntity});

      try {
         this.dataSourceOperator.query(SqlUtils.getCreateTableDdl(this.getDatabase(), this.getSchema(), tableEntity, columnDefs, primaryKeys, this.upperCaseSchema)).ignoreException((ex) -> {
            created.set(false);
            return ex.getErrorCode() == 2002;
         }).execute();
         LOG.debug("Table '{}.{}.{}' auto created", new Object[]{this.getDatabase(), this.getSchema(), tableEntity});
      } catch (SQLException var6) {
         throw new SQLException(String.format("Error creating table: '%s.%s.%s'", this.getDatabase(), this.getSchema(), tableEntity), var6);
      }

      return created.get();
   }

   private void addColumns(String tableEntity, TableDef tableDef, List columnDefs) throws SQLException {
      LOG.debug("Table '{}.{}.{}', adding the following columns {}", new Object[]{this.getDatabase(), this.getSchema(), tableEntity, columnDefs});
      Set currentColumns = ImmutableSet.copyOf(tableDef.getColumnNames());
      Iterator var5 = columnDefs.iterator();

      while(var5.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var5.next();
         if (!currentColumns.contains(columnDef.getName())) {
            try {
               this.dataSourceOperator.query(SqlUtils.getAddColumnAlterTableDdl(this.getDatabase(), this.getSchema(), tableEntity, columnDef, this.upperCaseSchema)).ignoreException((ex) -> {
                  return ex.getErrorCode() == 1430;
               }).execute();
            } catch (SQLException var8) {
               throw new SQLException(String.format("Error when adding column: Table '%s.%s.%s' Column '%s'", this.getDatabase(), this.getSchema(), tableEntity, columnDef.getName()), var8);
            }

            LOG.debug("Table '{}.{}.{}' column {} added", new Object[]{this.getDatabase(), this.getSchema(), tableEntity, columnDef.getName()});
         }
      }

   }

   private void addPrimaryKey(String tableEntity, TableDef tableDef, Set primaryKeyColumns) throws SQLException {
      LOG.debug("Table '{}.{}.{}', setting the following primary keys {}", new Object[]{this.getDatabase(), this.getSchema(), tableEntity, primaryKeyColumns});

      try {
         if (!tableDef.getPrimaryKeyColumns().isEmpty()) {
            this.dataSourceOperator.query(SqlUtils.getDropPrimaryKeyAlterTableDdl(this.getDatabase(), this.getSchema(), tableEntity, this.upperCaseSchema)).execute();
            Iterator var4 = tableDef.getPrimaryKeyColumns().iterator();

            while(var4.hasNext()) {
               String column = (String)var4.next();
               if (!primaryKeyColumns.contains(column)) {
                  this.dataSourceOperator.query(SqlUtils.getDropNotNullAlterTableDdl(this.getDatabase(), this.getSchema(), tableEntity, column, this.upperCaseSchema)).execute();
               }
            }
         }

         this.dataSourceOperator.query(SqlUtils.getAddPrimaryKeyAlterTableDdl(this.getDatabase(), this.getSchema(), tableEntity, primaryKeyColumns, this.upperCaseSchema)).execute();
      } catch (SQLException var6) {
         throw new SQLException(String.format("Error when adding primary keys: Table '%s.%s.%s' Primary key columns '%s'", this.getDatabase(), this.getSchema(), tableEntity, primaryKeyColumns), var6);
      }
   }

   public static class Builder {
      private DataSourceOperator dataSourceOperator;
      private String database;
      private String schema;
      private boolean autoCreate;
      private boolean upperCaseSchema;
      private boolean driftEnabled;

      public Builder setDataSourceOperator(DataSourceOperator dataSourceOperator) {
         this.dataSourceOperator = dataSourceOperator;
         return this;
      }

      public Builder setDatabase(String database) {
         this.database = database;
         return this;
      }

      public Builder setSchema(String schema) {
         this.schema = schema;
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
         Preconditions.checkState(this.dataSourceOperator != null, "dataSourceOperator cannot be NULL");
         Preconditions.checkState(this.database != null, "database cannot be NULL");
         Preconditions.checkState(this.schema != null, "schema cannot be NULL");
         return new JdbcTableDefStore(this.dataSourceOperator, this.database, this.schema, this.autoCreate, this.driftEnabled, this.upperCaseSchema);
      }
   }
}
