package com.streamsets.pipeline.stage.destination.definitions;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.DatabricksErrors;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTableDefStore implements TableDefStore {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTableDefStore.class);
   private final DataSourceOperator dataSourceOperator;
   private final String database;
   private final String schema;
   private final boolean upperCaseSchema;
   private final boolean isTableAutoCreate;
   private final String location;
   private final Map partitionColumns;
   private static final String[] PARTITIONS = new String[]{"# Partition Information", "# Partitioning"};

   public static Builder builder() {
      return new Builder();
   }

   public JdbcTableDefStore(DataSourceOperator dataSourceOperator, String database, String schema, boolean isTableAutoCreate, boolean upperCaseSchema, String location, Map partitionColumns) {
      this.dataSourceOperator = dataSourceOperator;
      this.database = SqlSchemaUtils.getEntityName(database, upperCaseSchema);
      this.schema = SqlSchemaUtils.getEntityName(schema, upperCaseSchema);
      this.upperCaseSchema = upperCaseSchema;
      this.isTableAutoCreate = isTableAutoCreate;
      this.location = location;
      this.partitionColumns = partitionColumns;
   }

   public boolean upperCaseSchema() {
      return this.upperCaseSchema;
   }

   public String getDatabase() {
      return this.database;
   }

   public String getSchema() {
      return this.schema;
   }

   public TableDef get(String table) throws StageException {
      String tableEntity = SqlSchemaUtils.getEntityName(table, this.upperCaseSchema);

      try {
         ResultSet resultSet = this.dataSourceOperator.query(String.format("DESCRIBE TABLE %s", tableEntity)).retry(false).executeQuery();

         TableDef var12;
         try {
            List columns = new ArrayList();

            while(true) {
               if (resultSet.next()) {
                  ColumnDef column = (new ColumnDefImpl()).setName(resultSet.getString("col_name"));
                  if (!column.getName().trim().isEmpty() && !Arrays.asList(PARTITIONS).contains(column.getName())) {
                     String type = resultSet.getString("data_type");
                     ColumnType columnType = DatabricksColumnType.parse(StringUtils.upperCase(type));
                     if (columnType == null) {
                        throw new StageException(DatabricksErrors.DELTA_LAKE_13, new Object[]{tableEntity, column.getName(), type});
                     }

                     column.setType(columnType);
                     column.setTypeAsString(type);
                     columns.add(column);
                     continue;
                  }
               }

               var12 = (new TableDefImpl()).setDatabase(this.getDatabase()).setSchema(this.getSchema()).setName(tableEntity).setUpperCaseSchema(this.upperCaseSchema).setColumns(columns).setExists(!columns.isEmpty());
               break;
            }
         } catch (Throwable var9) {
            if (resultSet != null) {
               try {
                  resultSet.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (resultSet != null) {
            resultSet.close();
         }

         return var12;
      } catch (SQLException var10) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var10);
         if (this.isTableAutoCreate) {
            return (new TableDefImpl()).setDatabase(this.getDatabase()).setSchema(this.getSchema()).setName(tableEntity).setUpperCaseSchema(this.upperCaseSchema).setColumns(Collections.emptyList()).setExists(false);
         } else {
            LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_50, var10, new Object[]{table, errorInformation}));
            throw new StageException(DatabricksErrors.DELTA_LAKE_50, new Object[]{table, errorInformation, var10});
         }
      }
   }

   public TableDef queryDriftChanges(TableDef tableDef, DriftDetector.DriftResult result) throws StageException {
      String tableEntity = SqlSchemaUtils.getEntityName(tableDef.getName(), this.upperCaseSchema);
      List columnDefs = result.getNewColumns();
      LOG.debug("Table '{}', adding the following columns {}", tableEntity, columnDefs);
      boolean addColumns = true;

      try {
         if (this.isTableAutoCreate && !tableDef.exists()) {
            synchronized(this) {
               if (!tableDef.exists()) {
                  addColumns = this.executeCreateTableStatement(tableEntity, columnDefs);
                  tableDef.setExists(true);
               }
            }

            if (!addColumns) {
               LOG.debug("Table '{}' auto created", tableEntity);
            }
         }
      } catch (SQLException var13) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var13);
         LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_48, var13, new Object[]{tableDef.getName(), errorInformation}));
         throw new StageException(DatabricksErrors.DELTA_LAKE_48, new Object[]{tableDef.getName(), errorInformation, var13});
      }

      if (addColumns) {
         Set currentColumns = ImmutableSet.copyOf(tableDef.getColumnNames());
         Iterator var14 = columnDefs.iterator();

         while(var14.hasNext()) {
            ColumnDef columnDef = (ColumnDef)var14.next();

            try {
               if (!currentColumns.contains(columnDef.getName())) {
                  this.executeAlterTable(tableEntity, columnDef);
                  LOG.debug("Table '{}' column {} added", tableEntity, columnDef.getName());
               }
            } catch (SQLException var11) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
               LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_49, var11, new Object[]{tableDef.getName(), columnDef.getName(), errorInformation}));
               throw new StageException(DatabricksErrors.DELTA_LAKE_49, new Object[]{tableDef.getName(), columnDef.getName(), errorInformation, var11});
            }
         }
      }

      return this.get(tableEntity);
   }

   private void executeAlterTable(String tableEntity, ColumnDef columnDef) throws SQLException {
      this.dataSourceOperator.query(this.getAlterTableDdl(tableEntity, columnDef)).ignoreException((ex) -> {
         return ex.getMessage().contains("already exists");
      }).execute();
   }

   private boolean executeCreateTableStatement(String tableEntity, List columnDefs) throws SQLException {
      AtomicBoolean addColumns = new AtomicBoolean(false);
      String createTableQuery = this.getCreateTableDdl(tableEntity, columnDefs);
      LOG.info("Creating table using: {}", createTableQuery);
      this.dataSourceOperator.query(createTableQuery).ignoreException((ex) -> {
         addColumns.set(true);
         return ex.getMessage().contains("already exists");
      }).execute();
      return addColumns.get();
   }

   private String getCreateTableDdl(String tableEntity, List columnDefs) {
      String createQueryDdl = String.format("CREATE TABLE %s (%s) USING DELTA", SqlSchemaUtils.getEntityName(tableEntity, this.upperCaseSchema), columnDefs.stream().map((e) -> {
         return SqlSchemaUtils.getEntityName(e.getName(), this.upperCaseSchema).concat(" ").concat(e.getTypeAsString());
      }).collect(Collectors.joining(", ")));
      if (StringUtils.isNotBlank(this.location)) {
         createQueryDdl = createQueryDdl.concat(String.format(" LOCATION '%s%s'", this.location, SqlSchemaUtils.getEntityName(tableEntity, this.upperCaseSchema)));
      }

      if (!this.partitionColumns.isEmpty()) {
         String columnToPartitionBy = this.partitionColumns.containsKey(tableEntity) ? (String)this.partitionColumns.get(tableEntity) : (String)this.partitionColumns.get("streamsets_default_partition_column_for_EL_tables");
         List tableColumns = (List)columnDefs.stream().map(ColumnDef::getName).collect(Collectors.toList());
         List columnsToPartitionBy = (List)Arrays.stream(columnToPartitionBy.split(",")).map(String::toLowerCase).map(String::trim).collect(Collectors.toList());
         if (!tableColumns.containsAll(columnsToPartitionBy)) {
            throw new StageException(DatabricksErrors.DELTA_LAKE_42, new Object[]{tableEntity, columnToPartitionBy});
         }

         createQueryDdl = createQueryDdl.concat(String.format(" PARTITIONED BY (%s)", String.join(",", columnsToPartitionBy)));
      }

      return createQueryDdl;
   }

   private String getAlterTableDdl(String tableEntity, ColumnDef columnDef) {
      return String.format("ALTER TABLE %s ADD COLUMNS (%s %s)", SqlSchemaUtils.getEntityName(tableEntity, this.upperCaseSchema), SqlSchemaUtils.getEntityName(columnDef.getName(), this.upperCaseSchema), columnDef.getType());
   }

   public static class Builder {
      private DataSourceOperator dataSourceOperator;
      private String database;
      private String schema;
      private boolean isTableAutoCreate;
      private boolean upperCaseSchema;
      private String location;
      private Map partitionColumns;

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

      public Builder setTableAutoCreate(boolean tableAutoCreate) {
         this.isTableAutoCreate = tableAutoCreate;
         return this;
      }

      public Builder setUpperCaseSchema(boolean upperCaseSchema) {
         this.upperCaseSchema = upperCaseSchema;
         return this;
      }

      public Builder setLocation(String location) {
         this.location = location;
         return this;
      }

      public Builder setPartitionColumns(Map partitionColumns) {
         this.partitionColumns = partitionColumns;
         return this;
      }

      public TableDefStore build() {
         Preconditions.checkState(this.dataSourceOperator != null, "dataSource cannot be NULL");
         Preconditions.checkState(this.database != null, "database cannot be NULL");
         Preconditions.checkState(this.schema != null, "schema cannot be NULL");
         return new JdbcTableDefStore(this.dataSourceOperator, this.database, this.schema, this.isTableAutoCreate, this.upperCaseSchema, this.location, this.partitionColumns);
      }
   }
}
