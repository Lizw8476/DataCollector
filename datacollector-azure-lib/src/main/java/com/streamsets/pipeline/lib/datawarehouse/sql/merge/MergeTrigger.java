package com.streamsets.pipeline.lib.datawarehouse.sql.merge;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.LoadTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.datawarehouse.sql.copy.CopyIntoGenerator;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.ColumnType;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MergeTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(MergeTrigger.class);
   private final DataSource dataSource;
   private final MergeGenerator mergeGenerator;
   private final CopyIntoGenerator copyIntoGenerator;

   public MergeTrigger(DataSource dataSource, MergeGenerator mergeGenerator, CopyIntoGenerator copyIntoGenerator) {
      this.dataSource = dataSource;
      this.mergeGenerator = mergeGenerator;
      this.copyIntoGenerator = copyIntoGenerator;
   }

   public void process(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Starting merge of '{}' file", stagedFile);
      int recordsMerged = false;
      String temporaryTableName = String.format("sdc_tmp_%s", UUID.randomUUID().toString().replace("-", "_"));
      this.createTemporaryTable(tableDef, temporaryTableName);

      try {
         this.copyIntoTemporaryTable(tableDef, stagedFile, temporaryTableName);

         try {
            Connection connection = this.dataSource.getConnection();

            try {
               Statement statement = connection.createStatement();

               try {
                  String mergeSql = String.format(this.mergeGenerator.generate(tableDef, temporaryTableName), SqlSchemaUtils.getQuotedEntityName(tableDef.getSchema(), tableDef.isCaseInsensitive()), SqlSchemaUtils.getQuotedEntityName(temporaryTableName, tableDef.isCaseInsensitive()));
                  LOG.debug("Running merge command from temporary table to destination table:\n{}", mergeSql);
                  int recordsMerged = statement.executeUpdate(mergeSql);
                  LOG.debug("Finished merge of '{}' with '{}' records", stagedFile, recordsMerged);
               } catch (Throwable var18) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var17) {
                        var18.addSuppressed(var17);
                     }
                  }

                  throw var18;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var19) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var16) {
                     var19.addSuppressed(var16);
                  }
               }

               throw var19;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException var20) {
            LOG.warn("Merge failed with SQLException: {}", var20.getMessage());
            throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_22, new Object[]{stagedFile, var20});
         }
      } finally {
         this.dropTable(tableDef, temporaryTableName);
      }

   }

   private void dropTable(TableDef tableDef, String temporaryTableName) {
      LOG.debug("Dropping temporary table {}", temporaryTableName);

      try {
         Connection connection = this.dataSource.getConnection();

         try {
            Statement statement = connection.createStatement();

            try {
               statement.execute(String.format("DROP TABLE %s.%s", SqlSchemaUtils.getQuotedEntityName(tableDef.getSchema(), tableDef.isCaseInsensitive()), SqlSchemaUtils.getQuotedEntityName(temporaryTableName, tableDef.isCaseInsensitive())));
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
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var7) {
                  var10.addSuppressed(var7);
               }
            }

            throw var10;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException var11) {
         LOG.warn("An error occurred while trying to drop table {}: {}", temporaryTableName, var11.getMessage());
      }

   }

   private void copyIntoTemporaryTable(TableDef tableDef, String stagedFile, String temporaryTableName) {
      try {
         Connection connection = this.dataSource.getConnection();

         try {
            Statement statement = connection.createStatement();

            try {
               List columnDefs = new ArrayList();
               columnDefs.add((new ColumnDef()).setName("_CDC_OP_").setType(ColumnType.INT));
               columnDefs.addAll(tableDef.getColumns());
               TableDef temporaryTableDef = (new TableDef()).setName(temporaryTableName).setDatabase(tableDef.getDatabase()).setSchema(tableDef.getSchema()).setUpperCaseSchema(tableDef.isCaseInsensitive()).setColumns(tableDef.getColumns()).setPrimaryKeyColumns(tableDef.getPrimaryKeyColumns()).setExists(true);
               String copyIntoQuery = this.copyIntoGenerator.generate(temporaryTableDef, stagedFile);
               statement.execute(copyIntoQuery);
            } catch (Throwable var11) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var12) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var9) {
                  var12.addSuppressed(var9);
               }
            }

            throw var12;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (SQLException var13) {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_23, new Object[]{stagedFile, var13});
      }
   }

   private void createTemporaryTable(TableDef tableDef, String temporaryTableName) {
      List columns = new ArrayList(tableDef.getColumns());
      Set primaryKeyColumns = null;
      List pkColumnList = tableDef.getPrimaryKeyColumns();
      if (pkColumnList != null && !pkColumnList.isEmpty()) {
         primaryKeyColumns = new HashSet(pkColumnList);
      }

      columns.add(0, (new ColumnDef()).setName("_CDC_OP_").setType(ColumnType.VARCHAR));

      try {
         Connection connection = this.dataSource.getConnection();

         try {
            Statement statement = connection.createStatement();

            try {
               String createTableQuery = String.format("CREATE TABLE %s.%s.%s ( %s )", SqlSchemaUtils.getQuotedEntityName(tableDef.getDatabase(), tableDef.isCaseInsensitive()), SqlSchemaUtils.getQuotedEntityName(tableDef.getSchema(), tableDef.isCaseInsensitive()), SqlSchemaUtils.getQuotedEntityName(temporaryTableName, tableDef.isCaseInsensitive()), SqlSchemaUtils.getColumnsDefinitionDdl(columns, primaryKeyColumns));
               LOG.debug("Creating temporary table like:\n{}", createTableQuery);
               statement.execute(createTableQuery);
            } catch (Throwable var12) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }
               }

               throw var12;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var13) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var10) {
                  var13.addSuppressed(var10);
               }
            }

            throw var13;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (SQLException var14) {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_24, new Object[]{temporaryTableName, var14});
      }
   }
}
