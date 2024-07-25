package com.streamsets.pipeline.stage.destination.definitions;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.config.Errors;
import com.streamsets.pipeline.stage.destination.utils.SqlUtils;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTableDefStore implements TableDefStore {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTableDefStore.class);
   private final HikariDataSource dataSource;
   private final String database;
   private final String schema;
   private final boolean upperCaseSchema;
   private final boolean autoCreate;
   private final boolean driftEnabled;

   public static Builder builder() {
      return new Builder();
   }

   public JdbcTableDefStore(HikariDataSource dataSource, String database, String schema, boolean autoCreate, boolean driftEnabled, boolean upperCaseSchema) {
      this.dataSource = dataSource;
      this.database = SqlSchemaUtils.getEntityName(database, upperCaseSchema);
      this.schema = SqlSchemaUtils.getEntityName(schema, upperCaseSchema);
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
      return this.schema;
   }

   public TableDef get(String table) throws StageException {
      try {
         Connection connection = this.dataSource.getConnection();

         TableDef var32;
         try {
            PreparedStatement columnsStatement = connection.prepareStatement(SqlUtils.getHelpTableDdl(table, this.getSchema(), this.upperCaseSchema));

            try {
               PreparedStatement pkStatement = connection.prepareStatement(SqlUtils.getTablePrimaryKeys(table, this.upperCaseSchema));

               try {
                  ResultSet columnsResultSet = columnsStatement.executeQuery();

                  try {
                     ResultSet pksResultSet = pkStatement.executeQuery();

                     try {
                        List columns = new ArrayList();
                        Pattern sizeRemovalPattern = Pattern.compile("\\(\\d+\\)");
                        Pattern underscorePattern = Pattern.compile(" ");

                        while(true) {
                           if (!columnsResultSet.next()) {
                              List primaryKeyColumns = new ArrayList();

                              while(pksResultSet.next()) {
                                 primaryKeyColumns.add(pksResultSet.getString("COLUMN_NAME"));
                              }

                              var32 = (new TableDefImpl()).setDatabase(this.getDatabase()).setName(table).setUpperCaseSchema(this.upperCaseSchema).setColumns(columns).setPrimaryKeyColumns(primaryKeyColumns).setExists(!columns.isEmpty());
                              break;
                           }

                           ColumnDef column = (new ColumnDefImpl()).setName(columnsResultSet.getString("COLUMN_NAME"));
                           String type = columnsResultSet.getString("DATA_TYPE");
                           String nullable = columnsResultSet.getString("NULLABLE");
                           int dataLength = columnsResultSet.getInt("DATA_LENGTH");
                           int precision = columnsResultSet.getInt("DATA_PRECISION");
                           int scale = columnsResultSet.getInt("DATA_SCALE");
                           String oracleType = type;
                           Matcher sizeRemovalMatcher = sizeRemovalPattern.matcher(type);
                           if (sizeRemovalMatcher.find()) {
                              oracleType = sizeRemovalMatcher.replaceAll("");
                           }

                           Matcher underscoreMatcher = underscorePattern.matcher(oracleType);
                           if (underscoreMatcher.find()) {
                              oracleType = underscoreMatcher.replaceAll("_");
                           }

                           OracleBrandedColumnType columnType = OracleBrandedColumnType.parse(StringUtils.upperCase(oracleType));
                           if (columnType == null) {
                              throw new StageException(Errors.JDBC_ORACLE_04, new Object[]{table, column.getName(), type});
                           }

                           column.setType(columnType);
                           column.setTypeAsString(columnType.toString());
                           columns.add(column);
                        }
                     } catch (Throwable var25) {
                        if (pksResultSet != null) {
                           try {
                              pksResultSet.close();
                           } catch (Throwable var24) {
                              var25.addSuppressed(var24);
                           }
                        }

                        throw var25;
                     }

                     if (pksResultSet != null) {
                        pksResultSet.close();
                     }
                  } catch (Throwable var26) {
                     if (columnsResultSet != null) {
                        try {
                           columnsResultSet.close();
                        } catch (Throwable var23) {
                           var26.addSuppressed(var23);
                        }
                     }

                     throw var26;
                  }

                  if (columnsResultSet != null) {
                     columnsResultSet.close();
                  }
               } catch (Throwable var27) {
                  if (pkStatement != null) {
                     try {
                        pkStatement.close();
                     } catch (Throwable var22) {
                        var27.addSuppressed(var22);
                     }
                  }

                  throw var27;
               }

               if (pkStatement != null) {
                  pkStatement.close();
               }
            } catch (Throwable var28) {
               if (columnsStatement != null) {
                  try {
                     columnsStatement.close();
                  } catch (Throwable var21) {
                     var28.addSuppressed(var21);
                  }
               }

               throw var28;
            }

            if (columnsStatement != null) {
               columnsStatement.close();
            }
         } catch (Throwable var29) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var20) {
                  var29.addSuppressed(var20);
               }
            }

            throw var29;
         }

         if (connection != null) {
            connection.close();
         }

         return var32;
      } catch (SQLException var30) {
         if (var30.getErrorCode() == 3807 && this.autoCreate) {
            return (new TableDefImpl()).setDatabase(this.getDatabase()).setName(table).setUpperCaseSchema(this.upperCaseSchema).setColumns(Collections.emptyList()).setPrimaryKeyColumns(Collections.emptyList()).setExists(false);
         } else {
            throw new StageException(Errors.JDBC_ORACLE_05, new Object[]{var30});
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
            throw new StageException(Errors.JDBC_ORACLE_05, new Object[]{var7});
         }
      }

      return this.get(tableEntity);
   }

   private boolean createTable(String tableEntity, List columnDefs, Set primaryKeys) throws SQLException {
      boolean created = false;
      LOG.debug("Creating table '{}.{}'", this.getSchema(), tableEntity);

      try {
         Connection connection = this.dataSource.getConnection();

         try {
            PreparedStatement createStatement = connection.prepareStatement(SqlUtils.getCreateTableDdl(this.getSchema(), tableEntity, columnDefs, primaryKeys, this.upperCaseSchema));
            createStatement.executeQuery();
            created = true;
            LOG.debug("Table '{}.{}' auto created", this.getSchema(), tableEntity);
         } catch (Throwable var9) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException var10) {
         if (var10.getErrorCode() != 3803) {
            throw new SQLException(String.format("Error creating table: '%s.%s'", this.getSchema(), tableEntity), var10);
         }

         LOG.warn("Table '{}.{}': already exists, ignoring SQL error", this.getSchema(), tableEntity);
      }

      return created;
   }

   private void addColumns(String tableEntity, TableDef tableDef, List columnDefs) throws SQLException {
      LOG.debug("Table '{}.{}', adding the following columns {}", new Object[]{this.getSchema(), tableEntity, columnDefs});
      Set currentColumns = ImmutableSet.copyOf(tableDef.getColumnNames());
      Iterator var5 = columnDefs.iterator();

      while(var5.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var5.next();
         String columnName = this.upperCaseSchema ? columnDef.getName().toUpperCase() : columnDef.getName();
         if (!this.upperCaseSchema) {
            Iterator var8 = currentColumns.iterator();

            while(var8.hasNext()) {
               String existingColumn = (String)var8.next();
               if (!existingColumn.equals(columnName) && existingColumn.toUpperCase().equals(columnName.toUpperCase())) {
                  LOG.warn("A column named '{}' exists in the table with a different casing: '{}'. Review casing for both columns or consider enabling the Upper Case Schema option.", columnName, existingColumn);
               }
            }
         }

         if (!currentColumns.contains(columnName)) {
            try {
               Connection connection = this.dataSource.getConnection();

               try {
                  PreparedStatement addColumnsStatement = connection.prepareStatement(SqlUtils.getAddColumnAlterTableDdl(this.getSchema(), tableEntity, columnDef, this.upperCaseSchema));
                  addColumnsStatement.executeQuery();
               } catch (Throwable var12) {
                  if (connection != null) {
                     try {
                        connection.close();
                     } catch (Throwable var11) {
                        var12.addSuppressed(var11);
                     }
                  }

                  throw var12;
               }

               if (connection != null) {
                  connection.close();
               }
            } catch (SQLException var13) {
               throw new SQLException(String.format("Error when adding column: Table '%s.%s' Column '%s'", this.getSchema(), tableEntity, columnDef.getName()), var13);
            }

            LOG.debug("Table '{}.{}' column {} added", new Object[]{this.getSchema(), tableEntity, columnDef.getName()});
         }
      }

   }

   public static class Builder {
      private HikariDataSource dataSource;
      private String database;
      private String schema;
      private boolean autoCreate;
      private boolean driftEnabled;
      private boolean upperCaseSchema;

      public Builder setDataSource(HikariDataSource dataSource) {
         this.dataSource = dataSource;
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
         Preconditions.checkState(this.dataSource != null, "dataSource cannot be NULL");
         Preconditions.checkState(this.database != null, "database cannot be NULL");
         return new JdbcTableDefStore(this.dataSource, this.database, this.schema, this.autoCreate, this.driftEnabled, this.upperCaseSchema);
      }
   }
}
