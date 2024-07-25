package com.streamsets.pipeline.stage.origin.bulkload;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.OracleErrorCodeRetriever;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OracleSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(OracleSource.class);
   private static final String ORACLE_DRIVER = "OracleDriver";
   private static final String CONNECTION_PATH = "hikariConfigBean.connection.";
   private static final String CONNECTION_STRING_PATH = "hikariConfigBean.connection.connectionString";
   private static final String TABLES_PATH = "oracleSourceConfigBean.tablesWithSchema";
   private HikariDataSource dataSource = null;
   private Connection connection = null;
   private ExecutorService executorService;
   private ExecutorCompletionService completionService;
   private final OracleSourceConfigBean conf;
   private final JdbcHikariPoolConfigBean hikariConfigBean;
   private final OracleUtil oracleUtil;

   OracleSource(OracleSourceConfigBean oracleSourceConfigBean, JdbcHikariPoolConfigBean hikariConfigBean) {
      this.conf = oracleSourceConfigBean;
      this.hikariConfigBean = hikariConfigBean;
      this.oracleUtil = new OracleUtil();
   }

   protected List init() {
      List issues = this.hikariConfigBean.validateConfigs(this.getContext());
      if (Collections.list(DriverManager.getDrivers()).stream().noneMatch((driver) -> {
         return driver.toString().contains("OracleDriver");
      })) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(null, null, Errors.ORACLE_08, new Object[0]));
      }

      if (issues.isEmpty()) {
         try {
            this.dataSource = this.oracleUtil.createDataSourceForRead(this.hikariConfigBean);
         } catch (StageException var5) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var5.getErrorCode(), var5.getParams()));
         }
      }

      if (this.conf.tablesWithSchema.isEmpty()) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "oracleSourceConfigBean.tablesWithSchema", Errors.ORACLE_20, new Object[0]));
      }

      Iterator var2 = this.conf.tablesWithSchema.iterator();

      while(var2.hasNext()) {
         SchemaAndTableConfigBean schemaAndTable = (SchemaAndTableConfigBean)var2.next();
         if (schemaAndTable.getTable().isEmpty()) {
            if (schemaAndTable.getSchema().isEmpty()) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "oracleSourceConfigBean.tablesWithSchema", Errors.ORACLE_13, new Object[0]));
            } else {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "oracleSourceConfigBean.tablesWithSchema", Errors.ORACLE_12, new Object[]{schemaAndTable.getSchema()}));
            }
         }
      }

      if (issues.isEmpty()) {
         try {
            this.connection = this.createDatabaseConnection();
         } catch (StageException var4) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var4.getErrorCode(), var4.getParams()));
         }
      }

      if (issues.isEmpty()) {
         this.executorService = new SafeScheduledExecutorService(this.getNumberOfThreads(), "Oracle Runner - ");
         this.completionService = new ExecutorCompletionService(this.executorService);
      }

      return issues;
   }

   public void produce(Map offsetMap, int maxBatchSize) {
      int batchSize = Math.min(maxBatchSize, this.conf.maxBatchSize);
      TaskHandler taskHandler = new TaskHandler(this.connection, this.conf);
      List taskList = taskHandler.createTasksFromDBInformationAndOffsets();
      LOG.info("{} tasks created to consume all the information", taskList.size());
      EventHandler eventHandler = new EventHandler(taskList);
      taskList.forEach((task) -> {
         OracleRunnable runnable = this.getOracleRunnable(batchSize, task, eventHandler);
         this.completionService.submit(runnable, null);
      });

      for(int i = 0; i < taskList.size(); ++i) {
         try {
            this.completionService.take().get();
         } catch (ExecutionException var10) {
            LOG.error("An execution error occurred while waiting for the stage to complete all the processes after the pipeline was stopped: {}", var10.getMessage(), var10);
            Throwable rootCause = Throwables.getRootCause(var10);
            if (rootCause instanceof StageException) {
               throw (StageException)rootCause;
            }

            throw new StageException(Errors.ORACLE_06, new Object[]{rootCause});
         } catch (InterruptedException var11) {
            LOG.error("Interrupted Exception occurred when waiting for stage to complete all processes after the pipeline was stopped: {}", var11.getMessage(), var11);
            Thread.currentThread().interrupt();
         }
      }

   }

   private void shutdownExecutorIfNeeded() {
      if (this.executorService != null && !this.executorService.isTerminated()) {
         LOG.info("Shutting down executor service");
         this.executorService.shutdown();
      }

   }

   public void destroy() {
      super.destroy();
      this.shutdownExecutorIfNeeded();
      if (this.dataSource != null && !this.dataSource.isClosed()) {
         try {
            if (this.connection != null && !this.connection.isClosed()) {
               this.connection.close();
            }
         } catch (SQLException var2) {
            LOG.debug("Exception caught while trying to close connection: {}", ErrorInformationRetriever.retrieveErrorCause(var2));
         }

         this.dataSource.close();
      }

   }

   private Connection createDatabaseConnection() {
      try {
         Connection validationConnection = this.dataSource.getConnection();
         if (this.conf.applyIsolationLevel) {
            validationConnection.setTransactionIsolation(8);
         }

         Statement statement = validationConnection.createStatement();

         try {
            statement.setFetchSize(1);
            statement.setMaxRows(1);
            statement.executeQuery("SELECT * FROM dual");
         } catch (Throwable var6) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (statement != null) {
            statement.close();
         }

         return validationConnection;
      } catch (SQLException var7) {
         String formattedError = ErrorInformationRetriever.retrieveErrorCause(var7);
         ErrorCode errorCode = OracleErrorCodeRetriever.getInstance().getErrorCodeFromException(var7);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var7, new Object[]{formattedError}));
         throw new StageException(errorCode, new Object[]{formattedError, var7});
      }
   }

   public int getNumberOfThreads() {
      return this.hikariConfigBean.maximumPoolSize;
   }

   private int getBatchesPerRequest() {
      return this.conf.batchesPerRequest;
   }

   private boolean stopPipelineOnSQLException() {
      return this.conf.stopThePipelineOnError;
   }

   private OracleRunnable getOracleRunnable(int batchSize, Task task, EventHandler eventHandler) {
      return (new OracleRunnableBuilder()).batchSize(batchSize).dataSource(this.dataSource).context((PushSource.Context)this.getContext()).useIsolationLevels(this.conf.applyIsolationLevel).task(task).batchesPerRequest(this.getBatchesPerRequest()).stopThePipelineOnError(this.stopPipelineOnSQLException()).eventHandler(eventHandler).build();
   }
}
