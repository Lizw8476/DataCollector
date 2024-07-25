package com.streamsets.pipeline.stage.origin.snowflake;

import com.codahale.metrics.Timer;
import com.google.common.util.concurrent.MoreExecutors;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.origin.snowflake.runnable.SnowflakeRunnable;
import com.streamsets.pipeline.stage.origin.snowflake.utils.StageFileReaderPooledObjectFactory;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeBulkSource implements PushSource {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeBulkSource.class);
   private static final String PROCESSING_TIMER = "processing.timer";
   private static final String STAGING_TIMER = "staging.timer";
   private static final String TRIGGER_TIMER = "trigger.timer";
   private final SnowflakeBulkSourceConfigBean config;
   private int numThreads = 1;
   private PushSource.Context context;
   private GenericObjectPool stageFileReaderPool;
   private final Map tablesAndClauses = new HashMap();
   private StageFilePurger stageFilePurger;
   private ExecutorService executorService;
   private ExecutorCompletionService snowflakeRunnableCompletionService;
   private Timer processingTimer;
   private Timer stagingTimer;
   private Timer triggerTimer;

   public SnowflakeBulkSource(SnowflakeBulkSourceConfigBean config) {
      this.config = config;
   }

   public List init(Stage.Info info, PushSource.Context context) {
      this.context = context;
      this.config.init(context);
      List issues = new ArrayList(this.config.init(context));
      if (issues.isEmpty()) {
         if (context.getRunnerId() == 0) {
            StringBuilder threadPrefixStringBuilder = new StringBuilder(context.getPipelineId());
            threadPrefixStringBuilder.append(" - ");
            threadPrefixStringBuilder.append(context.getStageInfo().getName());
            threadPrefixStringBuilder.append(" - ");
            threadPrefixStringBuilder.append("Snowflake Table Jdbc Runner - ");
            this.numThreads = Math.max(context.getRunnerCount(), this.config.getNumThreads());
            if (this.numThreads == 1) {
               this.executorService = MoreExecutors.newDirectExecutorService();
            } else {
               this.executorService = new SafeScheduledExecutorService(this.numThreads, threadPrefixStringBuilder.toString());
            }

            context.getStageRunnerSharedMap().put("snowflakeBulkSource.executorService", this.executorService);
            GenericObjectPoolConfig stageFileReaderPoolConfig = new GenericObjectPoolConfig();
            stageFileReaderPoolConfig.setMinIdle(this.numThreads);
            stageFileReaderPoolConfig.setMaxIdle(this.numThreads);
            stageFileReaderPoolConfig.setMaxTotal(this.numThreads);
            this.stageFileReaderPool = new GenericObjectPool(new StageFileReaderPooledObjectFactory(this.config), stageFileReaderPoolConfig);
            context.getStageRunnerSharedMap().put("snowflakeBulkSource.stageFileReaderPool", this.stageFileReaderPool);
            this.setGeographyOutputFormat(this.config.getGeographyOutputFormat());
            issues.addAll(this.generateMatchingTablesAndViewsInformation());
         } else {
            this.executorService = (ExecutorService)context.getStageRunnerSharedMap().get("snowflakeBulkSource.executorService");
            this.stageFileReaderPool = (GenericObjectPool)context.getStageRunnerSharedMap().get("snowflakeBulkSource.stageFileReaderPool");
         }

         this.snowflakeRunnableCompletionService = new ExecutorCompletionService(this.executorService);
         this.stageFilePurger = this.config.getStageFilePurger();
      }

      if (issues.isEmpty()) {
         this.prepareCustomMetrics();
      }

      return issues;
   }

   private void setGeographyOutputFormat(String format) {
      String query = String.format("ALTER SESSION SET GEOGRAPHY_OUTPUT_FORMAT='%s'", format);

      try {
         this.config.getDataSourceOperator().query(query).execute();
      } catch (SQLException var5) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var5);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_94, var5, new Object[]{errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_94, new Object[]{errorInformation, var5});
      }
   }

   private List generateMatchingTablesAndViewsInformation() {
      List issues = new ArrayList();
      TableDefStore var10001 = this.config.getTableDefStore();
      SnowflakeBulkSourceConfigBean var10002 = this.config;
      Objects.requireNonNull(var10002);
      this.generateMatchingTablesInformation(var10001, var10002::getShowTablesDdl);
      var10001 = this.config.getViewDefStore();
      var10002 = this.config;
      Objects.requireNonNull(var10002);
      this.generateMatchingTablesInformation(var10001, var10002::getShowViewsDdl);
      if (this.tablesAndClauses.isEmpty()) {
         issues.add(this.context.createConfigIssue("TABLE_DEFINITION", "config.snowflake.tableConfig.tablesInformation", Errors.SNOWFLAKE_85, new Object[0]));
      }

      LOG.info("Table Configuration pattern list resolved in '{}' tables to read data from", this.tablesAndClauses.size());
      return issues;
   }

   private void generateMatchingTablesInformation(TableDefStore tableDefStore, Function showQuery) {
      LOG.info("Resolving Table Configuration pattern list");
      Iterator var3 = this.config.snowflake.tableConfig.tablesInformation.iterator();

      while(var3.hasNext()) {
         TableInformationConfigBean tableInformation = (TableInformationConfigBean)var3.next();
         List tableNames = new ArrayList();
         String query = (String)showQuery.apply(tableInformation.inclusionPattern);

         String tableName;
         String previousWhereClause;
         try {
            ResultSet resultSet = this.config.getDataSourceOperator().query(query).executeWithResultSet();

            try {
               Pattern exclusionPattern = tableInformation.exclusionPattern == null ? null : Pattern.compile(tableInformation.exclusionPattern);

               label61:
               while(true) {
                  do {
                     if (!resultSet.next()) {
                        break label61;
                     }

                     previousWhereClause = resultSet.getString("name");
                  } while(exclusionPattern != null && exclusionPattern.matcher(previousWhereClause).matches());

                  LOG.debug("Table inclusion pattern '{}' and exclusion pattern '{}' resolved table '{}' to read data from", new Object[]{tableInformation.inclusionPattern, tableInformation.exclusionPattern, previousWhereClause});
                  tableNames.add(previousWhereClause);
               }
            } catch (Throwable var11) {
               if (resultSet != null) {
                  try {
                     resultSet.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (resultSet != null) {
               resultSet.close();
            }
         } catch (SQLException var12) {
            tableName = ErrorInformationRetriever.retrieveErrorCause(var12);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_95, var12, new Object[]{tableName}));
            throw new StageException(Errors.SNOWFLAKE_95, new Object[]{tableName, var12});
         }

         Iterator var13 = tableNames.iterator();

         while(var13.hasNext()) {
            tableName = (String)var13.next();
            previousWhereClause = (String)this.tablesAndClauses.put(tableDefStore.get(tableName), tableInformation.whereClause);
            if (previousWhereClause != null) {
               LOG.info("The table {} has been found at least twice in the configuration. Its Where Clause has been updated from '{}' to '{}' ", new Object[]{tableName, previousWhereClause, tableInformation.whereClause});
            }
         }
      }

   }

   public void destroy() {
      if (this.context.getRunnerId() == 0) {
         if (this.stageFileReaderPool != null) {
            LOG.info("Destroying Stage File Reader Pool");
            this.stageFileReaderPool.close();
         }

         if (this.executorService != null) {
            LOG.info("Shutting down executor service");
            this.executorService.shutdownNow();
         }
      }

      this.config.destroy();
   }

   public void produce(Map lastOffsets, int maxBatchSize) throws StageException {
      if (!Thread.currentThread().isInterrupted()) {
         List allFutures = new LinkedList();
         int index = 0;
         int submitsCount = 0;
         SnowflakeRunnable.Builder builder = SnowflakeRunnable.builder();
         builder.setContext(this.context).setMaxBatchSize(this.config.snowflake.maxBatchSize).setStageFileReaderPoolSize(this.config.snowflake.stageFileReaderPoolSize).setStageFileProcessorPoolSize(this.config.snowflake.stageFileProcessorPoolSize).setReadValuesAsString(this.config.snowflake.readValuesAsString).setStageFileAccessorPool(this.stageFileReaderPool).setStageFilePurger(this.stageFilePurger).setProcessingTimer(this.processingTimer).setStagingTimer(this.stagingTimer).setTriggerTimer(this.triggerTimer);

         for(Iterator var7 = this.tablesAndClauses.entrySet().iterator(); var7.hasNext(); ++submitsCount) {
            Map.Entry tableInfo = (Map.Entry)var7.next();
            if (Thread.currentThread().isInterrupted()) {
               break;
            }

            builder.setThreadNumber(index).setIsCompressed(this.config.getStageConfig().isCompressed()).setLoadTrigger(this.config.getLoadTrigger((TableDef)tableInfo.getKey(), (String)tableInfo.getValue(), this.config.getStageConfig().isCompressed())).setTableDef((TableDef)tableInfo.getKey());
            SnowflakeRunnable snowflakeRunnable = builder.build();
            ++index;
            allFutures.add(this.snowflakeRunnableCompletionService.submit(snowflakeRunnable));
         }

         for(int i = 0; i < submitsCount; ++i) {
            try {
               this.snowflakeRunnableCompletionService.take().get();
            } catch (ExecutionException var10) {
               if (var10.getCause() instanceof StageException) {
                  throw (StageException)var10.getCause();
               }

               LOG.error("ExecutionException when attempting to wait for all Snowflake runnables to complete, after context was stopped: {}", var10.getMessage(), var10);
            } catch (InterruptedException var11) {
               LOG.error("InterruptedException when attempting to wait for all Snowflake runnables to complete, after context was stopped: {}", var11.getMessage(), var11);
               this.cancelTasks(allFutures);
               Thread.currentThread().interrupt();
               break;
            }
         }
      }

   }

   protected void prepareCustomMetrics() {
      if (this.context.getRunnerId() == 0) {
         this.context.getStageRunnerSharedMap().put("processing.timer", this.context.createTimer("Processing"));
         this.context.getStageRunnerSharedMap().put("staging.timer", this.context.createTimer("Staging"));
         this.context.getStageRunnerSharedMap().put("trigger.timer", this.context.createTimer("TriggerLoad"));
      }

      this.processingTimer = (Timer)this.context.getStageRunnerSharedMap().get("processing.timer");
      this.stagingTimer = (Timer)this.context.getStageRunnerSharedMap().get("staging.timer");
      this.triggerTimer = (Timer)this.context.getStageRunnerSharedMap().get("trigger.timer");
   }

   private void cancelTasks(List futures) {
      futures.stream().filter((future) -> {
         return !future.isCancelled();
      }).forEach((future) -> {
         future.cancel(true);
      });
   }

   public int getNumberOfThreads() {
      return this.numThreads;
   }
}
