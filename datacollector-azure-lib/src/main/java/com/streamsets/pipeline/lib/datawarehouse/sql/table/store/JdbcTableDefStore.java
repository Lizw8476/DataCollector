package com.streamsets.pipeline.lib.datawarehouse.sql.table.store;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.ColumnType;
import com.streamsets.pipeline.stage.conf.datawarehouse.PartitionBoundary;
import com.streamsets.pipeline.stage.conf.datawarehouse.TableConfig;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTableDefStore implements TableDefStore {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTableDefStore.class);
   private static final int ENTITY_ALREADY_EXISTS_ERROR_CODE = 2714;
   private static final String SQL_OBTAIN_DISTRIBUTION_COLUMN_NAMES_TEMPLATE = "SELECT c.name FROM sys.columns AS c\nINNER JOIN sys.tables AS t ON t.object_id = c.object_id\nINNER JOIN sys.schemas AS s ON s.schema_id = t.schema_id\nINNER JOIN sys.pdw_column_distribution_properties AS d ON t.object_id = d.object_id AND d.column_id = c.column_id\nWHERE t.name = '%s' AND s.name = '%s' AND d.distribution_ordinal <> 0;";
   private final DataSource dataSource;
   private final String database;
   private final boolean caseInsensitive;
   private final TableConfig tableConfig;

   public static Builder builder() {
      return new Builder();
   }

   public JdbcTableDefStore(DataSource dataSource, String database, boolean caseInsensitive, TableConfig tableConfig) {
      this.dataSource = dataSource;
      this.database = SqlSchemaUtils.getEntityName(database, caseInsensitive);
      this.caseInsensitive = caseInsensitive;
      this.tableConfig = tableConfig;
   }

   public DataSource getDataSource() {
      return this.dataSource;
   }

   public String getDatabase() {
      return this.database;
   }

   public String getSchema() {
      return "";
   }

   public TableDef get(String tableReference) {
      String[] parsedTableRef = StringUtils.substringsBetween(tableReference, "[", "]");
      String schemaEntity = SqlSchemaUtils.getEntityName(parsedTableRef[0], this.caseInsensitive);
      String tableEntity = SqlSchemaUtils.getEntityName(parsedTableRef[1], this.caseInsensitive);

      try {
         Connection conn = this.getDataSource().getConnection();

         TableDef var23;
         try {
            DatabaseMetaData md = conn.getMetaData();
            ArrayList distributionColumns = this.getDistributionColumns(conn, tableEntity, schemaEntity);
            ResultSet resultSet = md.getColumns(this.getDatabase(), schemaEntity, tableEntity, "%");

            try {
               List columns = new ArrayList();

               while(resultSet.next()) {
                  ColumnDef column = (new ColumnDef()).setName(resultSet.getString(4));
                  String type = resultSet.getString(6).toUpperCase();
                  if (ColumnType.VARCHAR.name().equals(type) && resultSet.getInt(7) == 1) {
                     type = ColumnType.CHAR.name();
                  }

                  ColumnType columnType = ColumnType.parse(type);
                  if (columnType == null) {
                     throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_43, new Object[]{tableEntity, column.getName(), type});
                  }

                  column.setType(columnType);
                  column.setIsDistributionColumn(distributionColumns.contains(column.getName()));
                  columns.add(column);
               }

               List primaryKeyColumns = new ArrayList();
               ResultSet pkResultSet = md.getPrimaryKeys(this.getDatabase(), this.getSchema(), tableEntity);

               try {
                  if (pkResultSet != null) {
                     while(pkResultSet.next()) {
                        primaryKeyColumns.add(pkResultSet.getString(4));
                     }
                  }
               } catch (Throwable var17) {
                  if (pkResultSet != null) {
                     try {
                        pkResultSet.close();
                     } catch (Throwable var16) {
                        var17.addSuppressed(var16);
                     }
                  }

                  throw var17;
               }

               if (pkResultSet != null) {
                  pkResultSet.close();
               }

               var23 = (new TableDef()).setDatabase(this.getDatabase()).setSchema(schemaEntity).setName(tableEntity).setUpperCaseSchema(this.caseInsensitive).setColumns(columns).setPrimaryKeyColumns(primaryKeyColumns).setExists(!columns.isEmpty());
            } catch (Throwable var18) {
               if (resultSet != null) {
                  try {
                     resultSet.close();
                  } catch (Throwable var15) {
                     var18.addSuppressed(var15);
                  }
               }

               throw var18;
            }

            if (resultSet != null) {
               resultSet.close();
            }
         } catch (Throwable var19) {
            if (conn != null) {
               try {
                  conn.close();
               } catch (Throwable var14) {
                  var19.addSuppressed(var14);
               }
            }

            throw var19;
         }

         if (conn != null) {
            conn.close();
         }

         return var23;
      } catch (SQLException var20) {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_00, new Object[]{String.format("GET TABLE %s", tableReference), var20});
      }
   }

   private String getCreateTableDdl(String table, String schema, List columnDefs, List primaryKeyColumns) {
      Set primaryKeys = null;
      if (primaryKeyColumns != null && !primaryKeyColumns.isEmpty()) {
         primaryKeys = new HashSet(primaryKeyColumns);
      }

      String createDdl = String.format("CREATE TABLE %s.%s.%s ( %s )", SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), this.caseInsensitive), SqlSchemaUtils.getQuotedEntityName(schema, this.caseInsensitive), SqlSchemaUtils.getQuotedEntityName(table, this.caseInsensitive), SqlSchemaUtils.getColumnsDefinitionDdl(columnDefs, primaryKeys));
      String withBody = "";
      String distributionClause;
      if (this.tableConfig.getPartitionConfig().shouldWePartitionTable()) {
         String partitionColumn = this.caseInsensitive ? this.tableConfig.getPartitionConfig().getPartitionColumn().toUpperCase() : this.tableConfig.getPartitionConfig().getPartitionColumn();
         if (columnDefs.stream().map(ColumnDef::getName).noneMatch(Predicate.isEqual(partitionColumn))) {
            throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_15, new Object[]{partitionColumn});
         }

         String partitionRange = this.tableConfig.getPartitionConfig().getPartitionBoundaryRange().equals(PartitionBoundary.UPPER) ? "RANGE RIGHT" : "RANGE LEFT";
         distributionClause = (String)Arrays.stream(this.tableConfig.getPartitionConfig().getPartitionBoundaries().split(",")).map(String::trim).map((b) -> {
            return SqlSchemaUtils.getLiteralValue(b, this.getColumnType(partitionColumn, columnDefs));
         }).collect(Collectors.joining(", "));
         withBody = String.format("PARTITION (%s %s FOR VALUES ( %s ))", SqlSchemaUtils.getQuotedEntityName(partitionColumn), partitionRange, distributionClause);
      }

      if (this.tableConfig.getDistributionConfig().shouldWeDistributeTable()) {
         List distributionColumns = (List)Arrays.stream(this.tableConfig.getDistributionConfig().getDistributionColumns().split(",")).map(String::trim).map((c) -> {
            return this.caseInsensitive ? c.toUpperCase() : c;
         }).collect(Collectors.toList());
         List columnNames = (List)columnDefs.stream().map(ColumnDef::getName).collect(Collectors.toList());
         Iterator var14 = distributionColumns.iterator();

         while(var14.hasNext()) {
            String distributionColumn = (String)var14.next();
            if (!columnNames.contains(distributionColumn)) {
               throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_16, new Object[]{distributionColumn});
            }
         }

         distributionClause = String.format("DISTRIBUTION = HASH ( %s )", String.join(", ", distributionColumns));
         withBody = withBody.isEmpty() ? distributionClause : withBody.concat(", ").concat(distributionClause);
      }

      if (!withBody.isEmpty()) {
         createDdl = createDdl.concat(" ").concat(String.format("WITH ( %s )", withBody));
      }

      return createDdl;
   }

   public void createTable(TableDef tableDef) {
      String createTableSql = this.getCreateTableDdl(tableDef.getTableName(), tableDef.getSchema(), tableDef.getColumns(), tableDef.getPrimaryKeyColumns());

      try {
         Connection createTableCon = this.getDataSource().getConnection();

         try {
            Statement statement = createTableCon.createStatement();

            try {
               LOG.debug("Create table statement: {}", createTableSql);
               statement.execute(createTableSql);
               tableDef.setExists(true);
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
         } catch (Throwable var10) {
            if (createTableCon != null) {
               try {
                  createTableCon.close();
               } catch (Throwable var7) {
                  var10.addSuppressed(var7);
               }
            }

            throw var10;
         }

         if (createTableCon != null) {
            createTableCon.close();
         }
      } catch (SQLException var11) {
         if (var11.getErrorCode() != 2714) {
            throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_00, new Object[]{createTableSql, var11});
         }

         LOG.warn("Table '{}': already exists, ignoring SQL error", tableDef.getTableName());
      }

   }

   private String getCreateSchemaDdl(String schema) {
      return String.format("CREATE SCHEMA %s", SqlSchemaUtils.getQuotedEntityName(schema, this.caseInsensitive));
   }

   public void createSchema(TableDef tableDef) {
      String createSchemaSql = this.getCreateSchemaDdl(tableDef.getSchema());

      try {
         Connection createTableCon = this.getDataSource().getConnection();

         try {
            Statement statement = createTableCon.createStatement();

            try {
               LOG.debug("Create schema statement: {}", createSchemaSql);
               statement.execute(createSchemaSql);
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
         } catch (Throwable var10) {
            if (createTableCon != null) {
               try {
                  createTableCon.close();
               } catch (Throwable var7) {
                  var10.addSuppressed(var7);
               }
            }

            throw var10;
         }

         if (createTableCon != null) {
            createTableCon.close();
         }
      } catch (SQLException var11) {
         if (var11.getErrorCode() != 2714) {
            throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_00, new Object[]{createSchemaSql, var11});
         }

         LOG.warn("Schema '{}': already exists, ignoring SQL error", tableDef.getSchema());
      }

   }

   private String getAlterTableDdl(String fullTableName, ColumnDef columnDef) {
      return String.format("ALTER TABLE %s ADD %s", fullTableName, columnDef.getColumnForQuery());
   }

   public TableDef addColumns(TableDef tableDef, List columnDefs, List primaryKeys, Record record) throws StageException {
      String schemaEntity = tableDef.getSchema();
      String tableEntity = tableDef.getName();
      if (this.tableConfig.isAutoCreateTable() && !tableDef.exists()) {
         this.tableConfig.setElVars(record);
         tableDef = this.get(tableDef.getFullTableName());
         tableDef.setColumns(columnDefs);
         if (primaryKeys != null && !primaryKeys.isEmpty()) {
            tableDef.setPrimaryKeyColumns(primaryKeys);
            if (!this.tableConfig.getDistributionConfig().distributeTable) {
               this.tableConfig.getDistributionConfig().distributeTable = true;
               this.tableConfig.getDistributionConfig().distributionColumns = (String)primaryKeys.get(0);
            }
         }

         if (this.tableConfig.isAutoCreateSchema()) {
            this.createSchema(tableDef);
         }

         this.createTable(tableDef);
      } else if (this.tableConfig.isDataDriftEnabled()) {
         LOG.debug("Table '{}.{}.{}', adding the following columns {}", new Object[]{this.getDatabase(), schemaEntity, tableEntity, columnDefs});
         Set currentColumns = ImmutableSet.copyOf(tableDef.getColumnNames());
         Iterator var8 = columnDefs.iterator();

         while(true) {
            ColumnDef columnDef;
            do {
               if (!var8.hasNext()) {
                  return tableDef;
               }

               columnDef = (ColumnDef)var8.next();
            } while(currentColumns.contains(columnDef.getName()));

            String alterTableSql = this.getAlterTableDdl(tableDef.getFullTableName(), columnDef);

            try {
               Connection addColumnConn = this.getDataSource().getConnection();

               try {
                  Statement statement = addColumnConn.createStatement();

                  try {
                     statement.execute(alterTableSql);
                     tableDef.getColumns().add(columnDef);
                     LOG.debug("Table '{}.{}.{}' column {} added", new Object[]{this.getDatabase(), schemaEntity, tableEntity, columnDef.getName()});
                  } catch (Throwable var17) {
                     if (statement != null) {
                        try {
                           statement.close();
                        } catch (Throwable var16) {
                           var17.addSuppressed(var16);
                        }
                     }

                     throw var17;
                  }

                  if (statement != null) {
                     statement.close();
                  }
               } catch (Throwable var18) {
                  if (addColumnConn != null) {
                     try {
                        addColumnConn.close();
                     } catch (Throwable var15) {
                        var18.addSuppressed(var15);
                     }
                  }

                  throw var18;
               }

               if (addColumnConn != null) {
                  addColumnConn.close();
               }
            } catch (SQLException var19) {
               if (var19.getErrorCode() != 2705) {
                  throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_00, new Object[]{alterTableSql, var19});
               }

               tableDef = this.get(tableDef.getFullTableName());
               currentColumns = ImmutableSet.copyOf(tableDef.getColumnNames());
               LOG.warn("Table '{}.{}.{}' Column '{}' already exists, ignoring SQL error", new Object[]{this.getDatabase(), schemaEntity, tableEntity, columnDef.getName()});
            }
         }
      }

      return tableDef;
   }

   private ColumnType getColumnType(String columnName, List columnDefs) {
      ColumnType partitionColumnType = null;
      Iterator var4 = columnDefs.iterator();

      while(var4.hasNext()) {
         ColumnDef column = (ColumnDef)var4.next();
         if (column.getName().equals(columnName)) {
            partitionColumnType = column.getType();
            break;
         }
      }

      return partitionColumnType;
   }

   private ArrayList getDistributionColumns(Connection conn, String tableEntity, String schemaEntity) throws SQLException {
      try {
         Statement statement = conn.createStatement();

         ArrayList var7;
         try {
            ResultSet distributionColumnsRS = statement.executeQuery(String.format("SELECT c.name FROM sys.columns AS c\nINNER JOIN sys.tables AS t ON t.object_id = c.object_id\nINNER JOIN sys.schemas AS s ON s.schema_id = t.schema_id\nINNER JOIN sys.pdw_column_distribution_properties AS d ON t.object_id = d.object_id AND d.column_id = c.column_id\nWHERE t.name = '%s' AND s.name = '%s' AND d.distribution_ordinal <> 0;", tableEntity, schemaEntity));

            try {
               ArrayList distributionColumns = new ArrayList();

               while(distributionColumnsRS.next()) {
                  distributionColumns.add(distributionColumnsRS.getString(1));
               }

               var7 = distributionColumns;
            } catch (Throwable var10) {
               if (distributionColumnsRS != null) {
                  try {
                     distributionColumnsRS.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (distributionColumnsRS != null) {
               distributionColumnsRS.close();
            }
         } catch (Throwable var11) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var8) {
                  var11.addSuppressed(var8);
               }
            }

            throw var11;
         }

         if (statement != null) {
            statement.close();
         }

         return var7;
      } catch (SQLException var12) {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_54, new Object[]{var12});
      }
   }

   public static class Builder {
      private DataSource dataSource;
      private String database;
      private boolean caseInsensitive = true;
      private TableConfig tableConfig;

      public Builder setDataSource(DataSource dataSource) {
         this.dataSource = dataSource;
         return this;
      }

      public Builder setDatabase(String database) {
         this.database = database;
         return this;
      }

      public Builder setCaseInsensitive(boolean caseInsensitive) {
         this.caseInsensitive = caseInsensitive;
         return this;
      }

      public Builder setTableConfig(TableConfig tableConfig) {
         this.tableConfig = tableConfig;
         return this;
      }

      public TableDefStore build() {
         Preconditions.checkState(this.dataSource != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "dataSource");
         Preconditions.checkState(this.database != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "database");
         return new JdbcTableDefStore(this.dataSource, this.database, this.caseInsensitive, this.tableConfig);
      }
   }
}
