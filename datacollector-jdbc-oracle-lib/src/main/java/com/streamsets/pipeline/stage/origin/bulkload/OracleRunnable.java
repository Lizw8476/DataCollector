package com.streamsets.pipeline.stage.origin.bulkload;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.OracleErrorCodeRetriever;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OracleRunnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(OracleRunnable.class);
   private final PushSource.Context context;
   private final HikariDataSource dataSource;
   private final int batchesPerRequest;
   private final int batchSize;
   private final boolean stopThePipelineOnError;
   private final Task runnableTask;
   private final EventHandler eventHandler;
   private final boolean useIsolationLevels;
   private final OracleUtil oracleUtil;
   private ErrorRecordHandler errorRecordHandler;
   private String taskId;

   protected OracleRunnable(OracleRunnableBuilder oracleRunnableBuilder) {
      this.context = oracleRunnableBuilder.context;
      this.batchSize = oracleRunnableBuilder.batchSize;
      this.batchesPerRequest = oracleRunnableBuilder.batchesPerRequest;
      this.stopThePipelineOnError = oracleRunnableBuilder.stopThePipelineOnError;
      this.dataSource = oracleRunnableBuilder.dataSource;
      this.runnableTask = oracleRunnableBuilder.task;
      this.eventHandler = oracleRunnableBuilder.eventHandler;
      this.oracleUtil = new OracleUtil();
      this.useIsolationLevels = oracleRunnableBuilder.useIsolationLevels;
   }

   public void run() {
      if (!this.context.isStopped()) {
         try {
            if (this.runnableTask != null && this.runnableTask.getStatus() != TaskStatus.DONE && this.runnableTask.getStatus() != TaskStatus.FAILED) {
               this.taskId = this.getTaskID(this.runnableTask);
               this.executeTask(this.runnableTask);
            }
         } catch (StageException var2) {
            this.handleStageError(var2);
         }
      }

   }

   private void executeTask(Task currentTask) {
      BatchContext batchContext = this.context.startBatch();
      this.errorRecordHandler = new DefaultErrorRecordHandler(this.context, batchContext);
      String query = String.format(Queries.getSelectQuery(currentTask.isLastElement()), currentTask.getSchemaName(), currentTask.getTableName(), Queries.prepareBlock(currentTask.getCurrentPointer()), Queries.prepareBlock(currentTask.getBlockLastRowID()));
      long eventRowCount = 0L;

      ErrorCode errorCode;
      try {
         Connection connection = this.dataSource.getConnection();

         try {
            if (this.useIsolationLevels) {
               connection.setTransactionIsolation(8);
            }

            String errorInformation;
            try {
               Statement statement = connection.createStatement();

               try {
                  statement.setFetchSize(Math.min((int)Math.min(currentTask.getCount(), 2147483647L), 5 * this.batchSize));
                  statement.setMaxRows(0);

                  try {
                     ResultSet rs = statement.executeQuery(query);
                     rs.setFetchSize(this.batchesPerRequest * this.batchSize);
                     LOG.debug("Executing query: {}", query);
                     long rowCount = 0L;
                     BatchMaker batchMaker = batchContext.getBatchMaker();
                     currentTask.setStatus(TaskStatus.RUNNING);

                     while(rs.next() && !this.context.isStopped()) {
                        try {
                           Record record = this.processRow(rs, rowCount);
                           currentTask.setCurrentPointer(rs.getRowId("rowid").toString());
                           batchMaker.addRecord(record, new String[0]);
                           ++rowCount;
                           ++eventRowCount;
                           if (rowCount >= (long)this.batchSize) {
                              this.commitOffsetAndProcessBatch(currentTask, batchContext);
                              batchContext = this.context.startBatch();
                              batchMaker = batchContext.getBatchMaker();
                              rowCount = 0L;
                           }
                        } catch (SQLException var16) {
                           String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var16);
                           LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_19, var16, new Object[]{errorInformation}));
                           this.errorRecordHandler.onError(Errors.ORACLE_19, new Object[]{errorInformation});
                        } catch (StageException var17) {
                           LOG.warn("Skipping record due to a problem while reading it");
                        }
                     }
                  } catch (SQLException var18) {
                     errorInformation = ErrorInformationRetriever.retrieveErrorCause(var18);
                     LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_17, var18, new Object[]{currentTask.getSchemaName(), currentTask.getTableName(), errorInformation}));
                     throw new StageException(Errors.ORACLE_17, new Object[]{currentTask.getSchemaName(), currentTask.getTableName(), errorInformation, var18});
                  }

                  if (currentTask.getBlockLastRowID().equals(currentTask.getCurrentPointer())) {
                     currentTask.setCurrentPointer(currentTask.getBlockLastRowID());
                     currentTask.setStatus(TaskStatus.DONE);
                  }

                  this.commitOffsetAndProcessBatch(currentTask, batchContext);
                  if (currentTask.getStatus() == TaskStatus.DONE) {
                     this.eventHandler.decrementCounterForTable(currentTask.getSchemaName(), currentTask.getTableName(), this.context, eventRowCount);
                  }
               } catch (Throwable var19) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var15) {
                        var19.addSuppressed(var15);
                     }
                  }

                  throw var19;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (SQLException var20) {
               errorCode = OracleErrorCodeRetriever.getInstance().getErrorCodeFromException(var20);
               errorInformation = ErrorInformationRetriever.retrieveErrorCause(var20);
               LOG.error(ErrorLogFormatter.formatException(errorCode, var20, new Object[]{errorInformation}));
               this.handleException(new StageException(errorCode, new Object[]{errorInformation, var20}), currentTask, batchContext, eventRowCount);
            } catch (StageException var21) {
               this.handleException(var21, currentTask, batchContext, eventRowCount);
            }
         } catch (Throwable var22) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var14) {
                  var22.addSuppressed(var14);
               }
            }

            throw var22;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (SQLException var23) {
         String formattedError = ErrorInformationRetriever.retrieveErrorCause(var23);
         errorCode = OracleErrorCodeRetriever.getInstance().getErrorCodeFromException(var23);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var23, new Object[]{formattedError}));
         throw new StageException(errorCode, new Object[]{formattedError, var23});
      }
   }

   private void handleException(StageException e, Task currentTask, BatchContext batchContext, long eventRowCount) {
      this.context.reportError(e);
      if (!this.stopThePipelineOnError) {
         currentTask.setStatus(TaskStatus.FAILED);
      }

      this.commitOffsetAndProcessBatch(currentTask, batchContext);
      this.eventHandler.decrementCounterForTable(currentTask.getSchemaName(), currentTask.getTableName(), this.context, eventRowCount);
      if (this.stopThePipelineOnError) {
         throw e;
      }
   }

   private void commitOffsetAndProcessBatch(Task currentTask, BatchContext batchContext) {
      if (this.context.getDeliveryGuarantee() == DeliveryGuarantee.AT_LEAST_ONCE) {
         this.context.processBatch(batchContext);
      }

      this.context.commitOffset(this.taskId, currentTask.toString());
      if (this.context.getDeliveryGuarantee() == DeliveryGuarantee.AT_MOST_ONCE) {
         this.context.processBatch(batchContext);
      }

   }

   private String getTaskID(Task currentTask) {
      return String.format("%s.%s - %s", currentTask.getSchemaName(), currentTask.getTableName(), currentTask.getBlockFirstRowID());
   }

   private Record processRow(ResultSet resultSet, long rowCount) {
      LinkedHashMap fields = this.oracleUtil.resultSetToFields(resultSet, this.errorRecordHandler);
      String recordContext = String.format("%s::%d", this.taskId, rowCount);
      Record record = this.context.createRecord(recordContext);
      record.set(Field.create(fields));
      return record;
   }

   private void handleStageError(StageException exception) {
      String errorMessage = "A failure occurred";
      LOG.error("A failure occurred", exception);

      try {
         this.errorRecordHandler.onError(exception.getErrorCode(), new Object[]{exception.getParams(), exception});
      } catch (StageException var4) {
         LOG.error("Error when routing to stage error", var4);
         Throwables.propagate(var4);
      }

   }
}
