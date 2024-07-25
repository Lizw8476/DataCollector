package com.streamsets.pipeline.stage.origin.bulkload;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.OracleErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.SchemaAndTable;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TaskHandler {
   private static final Logger LOG = LoggerFactory.getLogger(TaskHandler.class);
   private List taskList;
   private final OracleSourceConfigBean oracleSourceConfigBean;
   private final Connection connection;
   private String schema = "";
   private static final String SQL_WILDCARD = "%";
   private static final String METADATA_SCHEMA = "TABLE_SCHEM";
   private static final String METADATA_TABLE = "TABLE_NAME";

   TaskHandler(Connection connection, OracleSourceConfigBean oracleSourceConfigBean) {
      this.connection = connection;
      this.oracleSourceConfigBean = oracleSourceConfigBean;
      this.taskList = new ArrayList();
   }

   List createTasksFromDBInformationAndOffsets() {
      List issues = new ArrayList();
      List listOfTables = this.resolveSchemaAndTableWildcards();
      if (listOfTables.isEmpty()) {
         throw new StageException(Errors.ORACLE_20, new Object[]{this.oracleSourceConfigBean.tablesWithSchema});
      } else {
         listOfTables.forEach((schemaAndTable) -> {
            if (!schemaAndTable.getTableName().isEmpty()) {
               try {
                  List tableTaskList = new ArrayList(this.createTaskInfoFromDB(schemaAndTable));
                  this.taskList.addAll(tableTaskList);
               } catch (StageException var4) {
                  issues.add(var4);
               }
            }

         });
         if (!issues.isEmpty()) {
            LOG.error("Failed to process at least one of the tables");
            throw (StageException)issues.get(0);
         } else {
            this.taskList = (List)this.taskList.stream().sorted(Comparator.comparing(Task::getFirstBlock)).collect(Collectors.toList());
            if (this.taskList.isEmpty()) {
               throw new StageException(Errors.ORACLE_15, new Object[]{this.oracleSourceConfigBean.tablesWithSchema});
            } else {
               return (List)this.taskList.stream().filter((task) -> {
                  return !task.getCount().equals(0L);
               }).collect(Collectors.toList());
            }
         }
      }
   }

   private List resolveSchemaAndTableWildcards() {
      OracleUtil oracleUtil = new OracleUtil();
      List listOfTables = new ArrayList();
      Iterator var3 = this.oracleSourceConfigBean.tablesWithSchema.iterator();

      while(var3.hasNext()) {
         SchemaAndTableConfigBean element = (SchemaAndTableConfigBean)var3.next();

         SchemaAndTable schemaAndTable;
         String errorInformation;
         try {
            schemaAndTable = new SchemaAndTable(element.getSchema().isEmpty() ? this.connection.getSchema() : element.getSchema(), element.getTable());
         } catch (SQLException var9) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
            ErrorCode errorCode = OracleErrorCodeRetriever.getInstance().getErrorCodeFromException(var9);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var9, new Object[]{errorInformation}));
            throw new StageException(errorCode, new Object[]{errorInformation, var9});
         }

         try {
            if (!schemaAndTable.getSchemaName().contains("%") && !schemaAndTable.getTableName().contains("%")) {
               listOfTables.add(schemaAndTable);
            } else {
               listOfTables.addAll(this.parseResultSetFromMetadata(oracleUtil.getSchemasAndTablesFromDBMetadata(this.connection, schemaAndTable)));
            }
         } catch (SQLException var10) {
            errorInformation = ErrorInformationRetriever.retrieveErrorCause(var10);
            LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_10, var10, new Object[]{schemaAndTable.getSchemaName(), schemaAndTable.getTableName(), errorInformation}));
            throw new StageException(Errors.ORACLE_10, new Object[]{schemaAndTable.getSchemaName(), schemaAndTable.getTableName(), errorInformation, var10});
         }
      }

      return (List)listOfTables.stream().distinct().collect(Collectors.toList());
   }

   private List parseResultSetFromMetadata(ResultSet resultSet) throws SQLException {
      List listOfTables = new ArrayList();

      try {
         while(resultSet.next()) {
            listOfTables.add(new SchemaAndTable(resultSet.getString("TABLE_SCHEM"), resultSet.getString("TABLE_NAME")));
         }

         return listOfTables;
      } catch (SQLException var5) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
         LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_14, var5, new Object[]{errorInformation}));
         throw new StageException(Errors.ORACLE_14, new Object[]{errorInformation, var5});
      }
   }

   private List createTaskInfoFromDB(SchemaAndTable schemaAndTable) {
      Task task = new Task(this.handleCaseSensitiveness(schemaAndTable.getTableName()), this.handleCaseSensitiveness(schemaAndTable.getSchemaName()));

      String errorInformation;
      try {
         Statement statement = this.connection.createStatement();

         List var10;
         try {
            try {
               if (task.getSchemaName().isEmpty()) {
                  if (this.schema.isEmpty()) {
                     this.schema = this.connection.getSchema();
                  }

                  task.setSchemaName(this.schema);
               }

               LOG.info("Start new table information gathering for {}.{}", task.getSchemaName(), task.getTableName());
               this.setFirstAndLastRowIDs(statement, task);
               this.setObjectIdForTable(statement, task);
               var10 = this.splitTaskInBlockTasks(statement, task);
            } catch (SQLException var7) {
               errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
               LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_03, var7, new Object[]{task.getSchemaName(), task.getTableName(), errorInformation}));
               throw new StageException(Errors.ORACLE_03, new Object[]{task.getSchemaName(), task.getTableName(), errorInformation, var7});
            }
         } catch (Throwable var8) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var6) {
                  var8.addSuppressed(var6);
               }
            }

            throw var8;
         }

         if (statement != null) {
            statement.close();
         }

         return var10;
      } catch (SQLException var9) {
         ErrorCode errorCode = OracleErrorCodeRetriever.getInstance().getErrorCodeFromException(var9);
         errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var9, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var9});
      }
   }

   private void setFirstAndLastRowIDs(Statement statement, Task task) throws SQLException {
      String query = String.format(Queries.getFirstAndLastRowID(), task.getSchemaName(), task.getTableName());
      LOG.trace("Retrieving the first and last ROWIDs of the table '{}.{}' with the query '{}'", new Object[]{task.getSchemaName(), task.getTableName(), query});
      ResultSet rs = statement.executeQuery(String.format(Queries.getFirstAndLastRowID(), task.getSchemaName(), task.getTableName()));
      if (rs.next()) {
         task.setFirstRowID(rs.getString(1));
         task.setLastRowID(rs.getString(2));
      } else {
         task.setFirstRowID("");
         task.setLastRowID("");
      }

      LOG.debug("Table '{}.{}' starts at '{}' and ends in '{}'", new Object[]{task.getSchemaName(), task.getTableName(), task.getFirstRowID(), task.getLastRowID()});
   }

   private void setObjectIdForTable(Statement statement, Task task) throws SQLException {
      String query = String.format(Queries.getGetObjectId(), task.getTableName());
      LOG.trace("Retrieving OBJECT_ID of the table '{}.{}' with the query '{}'", new Object[]{task.getSchemaName(), task.getTableName(), query});
      ResultSet rs = statement.executeQuery(query);

      try {
         if (rs.next()) {
            task.setObjectId(rs.getLong(1));
         }
      } catch (Throwable var8) {
         if (rs != null) {
            try {
               rs.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (rs != null) {
         rs.close();
      }

      LOG.debug("Table '{}.{}' has OBJECT_ID '{}'", new Object[]{task.getSchemaName(), task.getTableName(), task.getObjectId()});
   }

   private List splitTaskInBlockTasks(Statement statement, Task task) {
      String query = String.format(Queries.getGetBlocks(), task.getTableName(), task.getSchemaName());
      LOG.trace("Retrieving the blocks from table '{}.{}' with the query '{}'", new Object[]{task.getSchemaName(), task.getTableName(), query});

      try {
         ResultSet rs = statement.executeQuery(query);

         ArrayList var19;
         try {
            List tableTasks = new ArrayList();
            LinkedList blocksList = new LinkedList();

            while(rs.next()) {
               blocksList.add(rs.getLong(1));
            }

            if (!blocksList.isEmpty() && !Strings.isNullOrEmpty(task.getFirstRowID()) && !Strings.isNullOrEmpty(task.getLastRowID())) {
               Task tempTask = new Task(task.getTableName(), task.getSchemaName());
               LOG.debug("Table '{}.{}' is going to be split into {} tasks", new Object[]{task.getSchemaName(), task.getTableName(), blocksList.size()});

               for(Iterator var18 = blocksList.iterator(); var18.hasNext(); LOG.debug("Task from table '{}.{}' is going to cover from ROWID '{}' to '{}' ({} rows)", new Object[]{tempTask.getSchemaName(), tempTask.getTableName(), tempTask.getBlockFirstRowID(), tempTask.getBlockLastRowID(), tempTask.getCount()})) {
                  Long lastBlock = (Long)var18.next();
                  Task newTask = new Task(task, lastBlock);
                  if (((Long)blocksList.getFirst()).equals(lastBlock)) {
                     newTask.setFirstElement(true);
                  } else {
                     newTask.setFirstBlock(tempTask.getLastBlock());
                  }

                  if (((Long)blocksList.getLast()).equals(lastBlock)) {
                     newTask.setLastElement(true);
                  }

                  this.setTaskCountAndLimitRowIds(statement, newTask);
                  if (this.oracleSourceConfigBean.minimumTaskSize != -1 && tempTask.getCount() < (long)this.oracleSourceConfigBean.minimumTaskSize) {
                     tableTasks.remove(tempTask);
                     tempTask.setCount(tempTask.getCount() + task.getCount());
                     tempTask.setLastBlock(task.getLastBlock());
                     tempTask.setBlockLastRowID(task.getBlockLastRowID());
                     tempTask.setLastElement(tempTask.isLastElement() && task.isLastElement());
                     tableTasks.add(tempTask);
                     LOG.info("Merging tasks with previous one since the size was smaller than configured ({})", this.oracleSourceConfigBean.minimumTaskSize);
                  } else {
                     tableTasks.add(newTask);
                     tempTask = newTask;
                  }
               }
            } else {
               String countQuery = String.format(Queries.getCountQuerySingleTable(), task.getSchemaName(), task.getTableName());
               ResultSet rsCount = statement.executeQuery(countQuery);

               try {
                  long count;
                  for(count = 0L; rsCount.next(); count = rsCount.getLong(1)) {
                  }

                  if (count != 0L) {
                     throw new StageException(Errors.ORACLE_02, new Object[]{task.getSchemaName(), task.getTableName()});
                  }

                  LOG.info("Skipping table '{}.{}' because it's empty", task.getSchemaName(), task.getTableName());
               } catch (Throwable var13) {
                  if (rsCount != null) {
                     try {
                        rsCount.close();
                     } catch (Throwable var12) {
                        var13.addSuppressed(var12);
                     }
                  }

                  throw var13;
               }

               if (rsCount != null) {
                  rsCount.close();
               }
            }

            var19 = tableTasks;
         } catch (Throwable var14) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var11) {
                  var14.addSuppressed(var11);
               }
            }

            throw var14;
         }

         if (rs != null) {
            rs.close();
         }

         return var19;
      } catch (SQLException var15) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var15);
         LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_16, var15, new Object[]{errorInformation}));
         throw new StageException(Errors.ORACLE_16, new Object[]{errorInformation, var15});
      }
   }

   private void setTaskCountAndLimitRowIds(Statement statement, Task task) {
      String firstRowIdInBlock = task.isFirstElement() ? task.getFirstRowID() : this.getRowIdOfTheBlock(statement, task.getObjectId(), task.getFirstBlock(), task.getTableName(), task.getSchemaName());
      task.setBlockFirstRowID(firstRowIdInBlock);
      task.setCurrentPointer(firstRowIdInBlock);
      task.setBlockLastRowID(task.isLastElement() ? task.getLastRowID() : this.getRowIdOfTheBlock(statement, task.getObjectId(), task.getLastBlock(), task.getTableName(), task.getSchemaName()));
      this.setCountBetweenBlockRowIds(statement, task);
   }

   private void setCountBetweenBlockRowIds(Statement statement, Task task) {
      String query = String.format(Queries.getCountQuery(), task.getSchemaName(), task.getTableName(), Queries.prepareBlock(task.getBlockFirstRowID()), Queries.prepareBlock(task.getBlockLastRowID()));
      LOG.trace("Retrieving the number of rows for this block with the query '{}'", query);

      try {
         ResultSet rs = statement.executeQuery(query);

         try {
            while(rs.next()) {
               task.setCount(rs.getLong(1));
            }
         } catch (Throwable var8) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (rs != null) {
            rs.close();
         }

      } catch (SQLException var9) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
         LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_10, var9, new Object[]{task.getSchemaName(), task.getTableName(), errorInformation}));
         throw new StageException(Errors.ORACLE_10, new Object[]{task.getSchemaName(), task.getTableName(), errorInformation, var9});
      }
   }

   private String getRowIdOfTheBlock(Statement statement, Long objectId, Long blockId, String tableName, String schemaName) {
      String query = Queries.prepareBlock(objectId, blockId, tableName, schemaName);
      LOG.trace("Retrieving the rowID of a given block with query '{}'", query);

      String limitRowId;
      try {
         ResultSet rs = statement.executeQuery(query);

         String var9;
         try {
            limitRowId = "";

            while(true) {
               if (!rs.next()) {
                  var9 = limitRowId;
                  break;
               }

               limitRowId = rs.getString(1);
            }
         } catch (Throwable var11) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (rs != null) {
            rs.close();
         }

         return var9;
      } catch (SQLException var12) {
         limitRowId = ErrorInformationRetriever.retrieveErrorCause(var12);
         LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_10, var12, new Object[]{schemaName, tableName, limitRowId}));
         throw new StageException(Errors.ORACLE_10, new Object[]{schemaName, tableName, limitRowId, var12});
      }
   }

   private String handleCaseSensitiveness(String string) {
      return this.oracleSourceConfigBean.isCaseSensitive ? string : string.toUpperCase();
   }
}
