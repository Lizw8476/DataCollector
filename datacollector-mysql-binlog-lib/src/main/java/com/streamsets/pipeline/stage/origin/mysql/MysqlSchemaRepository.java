package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.event.TableMapEventMetadata;
import com.github.shyiko.mysql.binlog.event.deserialization.ColumnType;
import com.google.common.base.Optional;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.stage.origin.jdbc.DatabaseTable;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyMetaData;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.mysql.schema.Column;
import com.streamsets.pipeline.stage.origin.mysql.schema.DatabaseAndTable;
import com.streamsets.pipeline.stage.origin.mysql.schema.ExtendedDatabaseAndTable;
import com.streamsets.pipeline.stage.origin.mysql.schema.MysqlType;
import com.streamsets.pipeline.stage.origin.mysql.schema.TableImpl;
import com.vdurmont.semver4j.Semver;
import com.vdurmont.semver4j.Semver.SemverType;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MysqlSchemaRepository {
   private static final Logger LOG = LoggerFactory.getLogger(MysqlSchemaRepository.class);
   private final DataSource dataSource;
   private Semver databaseVersion;
   private String binlogRowMetadata;
   private final LoadingCache cache = CacheBuilder.newBuilder().build(new CacheLoader() {
      public Optional load(DatabaseAndTable databaseAndTable) throws Exception {
         return MysqlSchemaRepository.this.loadTable(databaseAndTable);
      }
   });

   public MysqlSchemaRepository(DataSource dataSource) {
      this.dataSource = dataSource;

      try {
         Connection connection = dataSource.getConnection();

         try {
            String error;
            try {
               DatabaseMetaData databaseMetaData = connection.getMetaData();
               this.databaseVersion = new Semver(databaseMetaData.getDatabaseProductVersion(), SemverType.LOOSE);
               if (this.databaseVersion.getMajor() < 8) {
                  LOG.warn("Your MySQL version is older than {}. Historical table structure changes tracking disabled", 8);
               }
            } catch (SQLException var10) {
               error = "Error retrieving database version";
               LOG.error(error, var10);
               throw new SchemaLoadException(error, var10);
            }

            try {
               PreparedStatement stmt = connection.prepareStatement("show variables where variable_name = 'binlog_row_metadata'");

               try {
                  try {
                     ResultSet result = stmt.executeQuery();

                     try {
                        if (result.next()) {
                           this.binlogRowMetadata = result.getString(2);
                        }
                     } catch (Throwable var11) {
                        if (result != null) {
                           try {
                              result.close();
                           } catch (Throwable var9) {
                              var11.addSuppressed(var9);
                           }
                        }

                        throw var11;
                     }

                     if (result != null) {
                        result.close();
                     }
                  } catch (SQLException var12) {
                     String error = "Error retrieving database version";
                     LOG.error(error, var12);
                     throw new SchemaLoadException(error, var12);
                  }
               } catch (Throwable var13) {
                  if (stmt != null) {
                     try {
                        stmt.close();
                     } catch (Throwable var8) {
                        var13.addSuppressed(var8);
                     }
                  }

                  throw var13;
               }

               if (stmt != null) {
                  stmt.close();
               }
            } catch (SQLException var14) {
               error = "Error retrieving database version";
               LOG.error(error, var14);
               throw new SchemaLoadException(error, var14);
            }
         } catch (Throwable var15) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var7) {
                  var15.addSuppressed(var7);
               }
            }

            throw var15;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (SQLException var16) {
         String error = "Error connecting to the database";
         LOG.error(error, var16);
         throw new SchemaLoadException(error, var16);
      }
   }

   public Optional getTable(ExtendedDatabaseAndTable extendedDatabaseAndTable) {
      try {
         return (Optional)this.cache.get(extendedDatabaseAndTable);
      } catch (UncheckedExecutionException | ExecutionException var3) {
         throw new SchemaLoadException(var3.getMessage(), (Throwable)(var3.getCause() != null ? var3.getCause() : var3));
      }
   }

   public void evictAll() {
      if (this.databaseVersion.getMajor() < 8 || !"FULL".equals(this.binlogRowMetadata)) {
         this.cache.invalidateAll();
      }

   }

   public void evict(String database, String table, long tableId) {
      this.cache.invalidate(new DatabaseAndTable(database, table, tableId));
   }

   private Optional loadTable(DatabaseAndTable databaseAndTable) {
      LOG.info("Loading metadata for '{}'.'{} - {}'", new Object[]{databaseAndTable.getDatabase(), databaseAndTable.getTable(), databaseAndTable.getTableId()});
      Optional optionalTable;
      if (databaseAndTable instanceof ExtendedDatabaseAndTable) {
         ExtendedDatabaseAndTable extendedDatabaseAndTable = (ExtendedDatabaseAndTable)databaseAndTable;
         if (extendedDatabaseAndTable.getTableMapEventData() != null) {
            if (extendedDatabaseAndTable.getTableMapEventData().getEventMetadata() != null && extendedDatabaseAndTable.getTableMapEventData().getEventMetadata().getColumnNames() != null) {
               optionalTable = this.loadTableFromEvent(extendedDatabaseAndTable);
            } else {
               if (this.databaseVersion.getMajor() >= 8) {
                  LOG.warn("Your BinLog configuration is not set as 'binlog_row_metadata=FULL'. This makes impossible to track properly historical table structure changes. Defaulting to current table specification.");
               } else {
                  LOG.warn("You are using a MySQL version older than {}. Historical table structure changes tracking unsupported. Defaulting to current table specification.", 8);
               }

               optionalTable = this.loadTableFromCatalog(databaseAndTable);
            }
         } else {
            LOG.warn("Loading table metadata with no event. This is unexpected but it means no issue unless you expect historical table structure changes tracking.");
            optionalTable = this.loadTableFromCatalog(databaseAndTable);
         }
      } else {
         LOG.warn("Loading table metadata with no table extended specification. This is unexpected but it means no issue unless you expect historical table structure changes tracking.");
         optionalTable = this.loadTableFromCatalog(databaseAndTable);
      }

      return optionalTable;
   }

   private Optional loadTableFromEvent(ExtendedDatabaseAndTable extendedDatabaseAndTable) {
      LOG.info("Loading metadata for '{}'.'{} - {}' from event", new Object[]{extendedDatabaseAndTable.getDatabase(), extendedDatabaseAndTable.getTable(), extendedDatabaseAndTable.getTableId()});
      TableMapEventMetadata tableMapEventMetadata = extendedDatabaseAndTable.getTableMapEventData().getEventMetadata();
      List columns = new ArrayList();

      String error;
      for(int i = 0; i < tableMapEventMetadata.getColumnNames().size(); ++i) {
         error = (String)tableMapEventMetadata.getColumnNames().get(i);
         ColumnType columnType = ColumnType.byCode(extendedDatabaseAndTable.getTableMapEventData().getColumnTypes()[i] & 255);
         MysqlType mysqlType = MysqlType.of(ColumnTypeConverter.getMySQLType(columnType));
         LOG.info("\tColumn `{}` of type '{}' mapped to {}", new Object[]{error, columnType.name(), mysqlType.name()});
         columns.add(new Column(error, mysqlType));
      }

      Optional table;
      if (columns.isEmpty()) {
         table = Optional.absent();
      } else {
         try {
            Connection connection = this.dataSource.getConnection();

            try {
               table = this.createTable(extendedDatabaseAndTable, columns, connection, true);
            } catch (Throwable var10) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException var11) {
            error = String.format("Connection error while loading table '%s.%s - %d' schema", extendedDatabaseAndTable.getDatabase(), extendedDatabaseAndTable.getTable(), extendedDatabaseAndTable.getTableId());
            LOG.error(error, var11);
            throw new SchemaLoadException(error, var11);
         }
      }

      return table;
   }

   private Optional loadTableFromCatalog(DatabaseAndTable databaseAndTable) {
      LOG.info("Loading metadata for '{}'.'{} - {}' from catalog", new Object[]{databaseAndTable.getDatabase(), databaseAndTable.getTable(), databaseAndTable.getTableId()});

      try {
         Connection conn = this.dataSource.getConnection();

         Optional table;
         try {
            PreparedStatement stmt = conn.prepareStatement("select column_name, column_type from information_schema.columns where table_schema = ? and table_name = ? order by ordinal_position");

            try {
               stmt.setString(1, databaseAndTable.getDatabase());
               stmt.setString(2, databaseAndTable.getTable());
               List columns = new ArrayList();
               ResultSet rs = stmt.executeQuery();

               try {
                  LOG.info("Loading schema for `{}`.`{}`", databaseAndTable.getDatabase(), databaseAndTable.getTable());

                  while(rs.next()) {
                     String columnName = rs.getString(1);
                     String columnType = rs.getString(2);
                     MysqlType mysqlType = MysqlType.of(columnType);
                     LOG.info("\tColumn `{}` of type '{}' mapped to {}", new Object[]{columnName, columnType, mysqlType.name()});
                     columns.add(new Column(columnName, mysqlType));
                  }
               } catch (Throwable var13) {
                  if (rs != null) {
                     try {
                        rs.close();
                     } catch (Throwable var12) {
                        var13.addSuppressed(var12);
                     }
                  }

                  throw var13;
               }

               if (rs != null) {
                  rs.close();
               }

               if (columns.isEmpty()) {
                  table = Optional.absent();
               } else {
                  table = this.createTable(databaseAndTable, columns, conn, false);
               }
            } catch (Throwable var14) {
               if (stmt != null) {
                  try {
                     stmt.close();
                  } catch (Throwable var11) {
                     var14.addSuppressed(var11);
                  }
               }

               throw var14;
            }

            if (stmt != null) {
               stmt.close();
            }
         } catch (Throwable var15) {
            if (conn != null) {
               try {
                  conn.close();
               } catch (Throwable var10) {
                  var15.addSuppressed(var10);
               }
            }

            throw var15;
         }

         if (conn != null) {
            conn.close();
         }

         return table;
      } catch (SQLException var16) {
         String error = String.format("Error getting columns for table '%s.%s - %d' schema", databaseAndTable.getDatabase(), databaseAndTable.getTable(), databaseAndTable.getTableId());
         LOG.error(error, var16);
         throw new SchemaLoadException(error, var16);
      }
   }

   private Optional createTable(DatabaseAndTable databaseAndTable, List columns, Connection connection, Boolean tableHasEventMetadata) {
      TableImpl table = new TableImpl(databaseAndTable.getDatabase(), databaseAndTable.getTable(), columns);
      this.setPrimaryKeysInformation(connection, databaseAndTable, table, tableHasEventMetadata);
      return Optional.of(table);
   }

   private void setPrimaryKeysInformation(Connection connection, DatabaseAndTable databaseAndTable, TableImpl table, Boolean tableHasEventMetadata) {
      if (tableHasEventMetadata) {
         TableMapEventMetadata tableMapEventMetadata = ((ExtendedDatabaseAndTable)databaseAndTable).getTableMapEventData().getEventMetadata();
         Iterator var6 = tableMapEventMetadata.getSimplePrimaryKeys().iterator();

         while(var6.hasNext()) {
            int primaryKeyIndex = (Integer)var6.next();
            table.getColumn(primaryKeyIndex).setIsPrimaryKey(true);
         }
      } else {
         List primaryKeys = UtilsProvider.getJdbcUtil().getPrimaryKeys(connection, databaseAndTable.getDatabase(), databaseAndTable.getTable());

         for(int columnIndex = 0; columnIndex < table.getNumberOfColumns(); ++columnIndex) {
            Column column = table.getColumn(columnIndex);
            if (primaryKeys.contains(column.getName())) {
               column.setIsPrimaryKey(true);
            }
         }
      }

      PrimaryKeyWarehouse primaryKeyWarehouse = new PrimaryKeyWarehouse(connection);
      DatabaseTable databaseTable = new DatabaseTable(databaseAndTable.getDatabase(), databaseAndTable.getTable(), "`");
      PrimaryKeyMetaData primaryKeyMetaData = primaryKeyWarehouse.getPrimaryKeyMetaData(databaseTable);
      table.setPrimaryKeyMetaData(primaryKeyMetaData);
   }

   public static class SchemaLoadException extends RuntimeException {
      public SchemaLoadException(String message, Throwable cause) {
         super(message, cause);
      }
   }
}
