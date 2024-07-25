package com.streamsets.pipeline.stage.origin.jdbc;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Strings;
import com.google.common.base.Throwables;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueList;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueString;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.*;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.SQLServerCDCSource;
import com.streamsets.pipeline.stage.origin.jdbc.table.PartitioningMode;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractTableJdbcSource extends BasePushSource implements TableMaxOffsetValueUpdater {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractTableJdbcSource.class);
   private static final Joiner NEW_LINE_JOINER = Joiner.on("\n");
   private static final String HIKARI_CONNECTION_CONFIG_PREFIX = "hikariConfigBean.connection.";
   private static final String CONNECTION_STRING = "hikariConfigBean.connection.connectionString";
   protected final HikariPoolConfigBean hikariConfigBean;
   protected final CommonSourceConfigBean commonSourceConfigBean;
   protected final TableJdbcConfigBean tableJdbcConfigBean;
   protected Map<String, TableContext> allTableContexts;
   private final Map<String, Integer> qualifiedTableNameToConfigIndex;
   private final Collection<Cache<TableRuntimeContext, TableReadContext>> toBeInvalidatedThreadCaches;
   private ScheduledExecutorService executorServiceForTableSpooler;
   private ScheduledExecutorService executorServiceForNoMoreDataDelay;
   private HikariDataSource hikariDataSource;
   protected ConnectionManager connectionManager;
   private Map<String, String> offsets = new HashMap<>();
   private ScheduledExecutorService executorService;
   private MultithreadedTableProvider tableOrderProvider;
   private int numberOfThreads;
   protected JdbcUtil jdbcUtil;
   protected TableContextUtil tableContextUtil;
   protected boolean isReconnect;
   protected Map<String, SQLServerCDCSource.SourceTableInfo> sourceTableInfoMap;
   private List runnables;

   public AbstractTableJdbcSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, TableJdbcConfigBean tableJdbcConfigBean) {
      this(hikariConfigBean, commonSourceConfigBean, tableJdbcConfigBean, UtilsProvider.getTableContextUtil());
   }

   public AbstractTableJdbcSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, TableJdbcConfigBean tableJdbcConfigBean, TableContextUtil tableContextUtil) {
      this.offsets = new HashMap();
      this.hikariConfigBean = hikariConfigBean;
      this.commonSourceConfigBean = commonSourceConfigBean;
      this.tableJdbcConfigBean = tableJdbcConfigBean;
      this.allTableContexts = new LinkedHashMap();
      this.qualifiedTableNameToConfigIndex = new HashMap();
      this.toBeInvalidatedThreadCaches = new ArrayList();
      this.tableContextUtil = tableContextUtil;
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
      this.isReconnect = false;
      this.sourceTableInfoMap = new HashMap();
      this.runnables = new LinkedList();
   }

   protected List init() {
      List issues = new ArrayList();
      PushSource.Context context = (PushSource.Context)this.getContext();
      issues.addAll(this.hikariConfigBean.validateConfigs(context));
      issues.addAll(this.commonSourceConfigBean.validateConfigs(context));
      this.validateTableJdbcConfigBean(context, this.hikariConfigBean.getVendor(), issues);
      if (this.tableJdbcConfigBean != null) {
         validateSchema(context, this.hikariConfigBean.getVendor(), this.hikariConfigBean.getConnectionString(), this.tableJdbcConfigBean.getTableConfigs(), issues);
      }

      if (issues.isEmpty()) {
         this.checkConnectionAndBootstrap(context, issues);
      }

      return issues;
   }

   @VisibleForTesting
   protected static void validateSchema(Stage.Context context, DatabaseVendor vendor, String connectionString, List tableConfigs, List issues) {
      if (vendor.isOneOf(DatabaseVendor.MYSQL, DatabaseVendor.MARIADB)) {
         TableConfigBean firstConfig = (TableConfigBean)tableConfigs.get(0);
         String schema = firstConfig.getSchema();
         if (!Strings.isNullOrEmpty(schema)) {
            String databaseName = JdbcUtil.getDatabaseNameFromCxnString(connectionString);
            if (!Strings.isNullOrEmpty(databaseName) && !schema.equals(databaseName)) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_38, new Object[]{vendor.toString()}));
            }
         }
      }

   }

   protected void checkConnectionAndBootstrap(Stage.Context context, List issues) {
      try {
         this.hikariDataSource = this.jdbcUtil.createDataSourceForRead(this.hikariConfigBean);
      } catch (StageException var14) {
         issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var14.getErrorCode(), var14.getParams()));
      }

      if (issues.isEmpty()) {
         try {
            this.connectionManager = new ConnectionManager(this.hikariConfigBean.getVendor(), this.hikariDataSource);
            this.getTables(this.getContext(), issues, this.connectionManager);
            this.publishLineageEvent(this.connectionManager);
            this.jdbcUtil.logDatabaseAndDriverInfo(this.connectionManager);
         } catch (SQLException var11) {
            ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var11);
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var11, new Object[]{errorInformation}));
            issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", errorCode, new Object[]{errorInformation}));
         } catch (StageException var12) {
            LOG.debug("Error when finding tables:", var12);
            issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", var12.getErrorCode(), var12.getParams()));
         } finally {
            Optional.ofNullable(this.connectionManager).ifPresent(ConnectionManager::closeConnection);
         }
      }

   }

   private Map decideMaxTableSlotsForThreads() {
      Map threadNumberToMaxQueueSize = new HashMap();
      if (this.tableJdbcConfigBean.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES) {
         int totalNumberOfTables = this.allTableContexts.size();
         int balancedQueueSize = totalNumberOfTables / this.numberOfThreads;
         IntStream.range(0, this.numberOfThreads).forEach((threadNumberx) -> {
            threadNumberToMaxQueueSize.put(threadNumberx, balancedQueueSize);
         });
         int toBeAssignedTableSlots = totalNumberOfTables % this.numberOfThreads;
         List threadNumbers = (List)IntStream.range(0, this.numberOfThreads).boxed().collect(Collectors.toList());
         Collections.shuffle(threadNumbers);
         threadNumbers = threadNumbers.subList(0, toBeAssignedTableSlots);
         Iterator var6 = threadNumbers.iterator();

         while(var6.hasNext()) {
            int threadNumber = (Integer)var6.next();
            threadNumberToMaxQueueSize.put(threadNumber, (Integer)threadNumberToMaxQueueSize.get(threadNumber) + 1);
         }
      } else {
         IntStream.range(0, this.numberOfThreads).forEach((threadNumberx) -> {
            threadNumberToMaxQueueSize.put(threadNumberx, 1);
         });
      }

      return threadNumberToMaxQueueSize;
   }

   private List validatePartitioningConfigs(Stage.Context context, List issues, Map allTableContexts, Map qualifiedTableNameToTableConfigIndex) {
      Iterator var5 = allTableContexts.entrySet().iterator();

      while(true) {
         TableContext table;
         String tableName;
         String partitionSize;
         do {
            do {
               if (!var5.hasNext()) {
                  return issues;
               }

               Map.Entry tableEntry = (Map.Entry)var5.next();
               table = (TableContext)tableEntry.getValue();
               tableName = table.getQualifiedName();
               if (table.getPartitioningMode() == PartitioningMode.REQUIRED && !table.isPartitionable()) {
                  List reasons = new LinkedList();
                  TableContext.isPartitionable(table, reasons);
                  partitionSize = StringUtils.join(reasons, ", ");
                  LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_36, new Object[]{tableName, partitionSize}));
                  Stage.ConfigIssue issue = context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_36, new Object[]{tableName, partitionSize});
                  if (qualifiedTableNameToTableConfigIndex.containsKey(tableName)) {
                  }

                  issues.add(issue);
               }
            } while(table.getPartitioningMode() == PartitioningMode.DISABLED);
         } while(!table.isPartitionable());

         Map.Entry entry = (Map.Entry)table.getOffsetColumnToType().entrySet().iterator().next();
         partitionSize = (String)table.getOffsetColumnToPartitionOffsetAdjustments().get(entry.getKey());
         int maxActivePartitions = table.getMaxNumActivePartitions();
         if (maxActivePartitions == 0 || maxActivePartitions == 1) {
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_31, new Object[]{maxActivePartitions, tableName}));
            issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_31, new Object[]{maxActivePartitions, tableName}));
         }

         TableContextUtil var10000 = this.tableContextUtil;
         String validationError = TableContextUtil.getPartitionSizeValidationError(this.hikariConfigBean.getVendor(), (Integer)entry.getValue(), (String)entry.getKey(), partitionSize);
         if (!Strings.isNullOrEmpty(validationError)) {
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_32, new Object[]{tableName, validationError}));
            issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_32, new Object[]{tableName, validationError}));
         }
      }
   }

   private void getTables(Stage.Context context, List issues, ConnectionManager connectionManager) throws StageException, SQLException {
      this.allTableContexts.clear();
      this.allTableContexts = this.listTablesForConfig((PushSource.Context)this.getContext(), issues, connectionManager);
      LOG.info("Selected Tables: \n {}", NEW_LINE_JOINER.join(this.allTableContexts.keySet()));
      if (this.allTableContexts.isEmpty() && !this.commonSourceConfigBean.allowLateTable) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_04, new Object[0]));
         issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_04, new Object[0]));
      } else {
         issues = this.validatePartitioningConfigs(context, issues, this.allTableContexts, this.qualifiedTableNameToConfigIndex);
         if (!issues.isEmpty()) {
            return;
         }

         this.numberOfThreads = this.tableJdbcConfigBean.numberOfThreads;
         TableOrderProvider tableOrderProvider = (new TableOrderProviderFactory(connectionManager.getConnection(), this.tableJdbcConfigBean.tableOrderStrategy)).create();

         try {
            tableOrderProvider.initialize(this.allTableContexts);
            if (this.tableOrderProvider == null) {
               this.tableOrderProvider = new MultithreadedTableProvider(this.allTableContexts, tableOrderProvider.getOrderedTables(), this.decideMaxTableSlotsForThreads(), this.numberOfThreads, this.tableJdbcConfigBean.batchTableStrategy, this);
            } else {
               this.tableOrderProvider.setTableContextMap(this.allTableContexts, tableOrderProvider.getOrderedTables());
            }
         } catch (ExecutionException var6) {
            LOG.error("Error during Table Order Provider Init", var6);
            throw new StageException(JdbcErrors.JDBC_67, new Object[]{var6.getMessage(), var6});
         }

         this.offsets = new ConcurrentHashMap();
      }

   }

   public int getNumberOfThreads() {
      return this.numberOfThreads;
   }

   public void produce(Map lastOffsets, int maxBatchSize) throws StageException {
      int batchSize = Math.min(maxBatchSize, this.commonSourceConfigBean.maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.commonSourceConfigBean.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(JdbcInitErrors.JDBC_INIT_44, new Object[]{maxBatchSize});
      }

      this.handleLastOffset(new HashMap(lastOffsets));

      try {
         this.executorService = new SafeScheduledExecutorService(this.numberOfThreads, "Table Jdbc Runner - ");
         ExecutorCompletionService completionService = new ExecutorCompletionService(this.executorService);
         List allFutures = new LinkedList();
         IntStream.range(0, this.numberOfThreads).forEach((threadNumber) -> {
            JdbcBaseRunnable runnable = this.createJdbcRunnableBuilder().context((PushSource.Context)this.getContext()).threadNumber(threadNumber).batchSize(batchSize).connectionManager(this.connectionManager).offsets(this.offsets).tableProvider(this.tableOrderProvider).tableReadContextCache(this.getTableReadContextCache(this.connectionManager, this.offsets)).commonSourceConfigBean(this.commonSourceConfigBean).tableJdbcConfigBean(this.tableJdbcConfigBean).queryRateLimiter(this.commonSourceConfigBean.creatQueryRateLimiter()).isReconnect(this.isReconnect).sourceTableInfo(this.sourceTableInfoMap).build();
            this.toBeInvalidatedThreadCaches.add(runnable.getTableReadContextCache());
            allFutures.add(completionService.submit(runnable, null));
            this.runnables.add(runnable);
         });
         if (this.commonSourceConfigBean.allowLateTable) {
            TableSpooler tableSpooler = new TableSpooler();
            this.executorServiceForTableSpooler = new SafeScheduledExecutorService(1, "Table Jdbc Runner - ");
            this.executorServiceForTableSpooler.scheduleWithFixedDelay(tableSpooler, 0L, this.commonSourceConfigBean.newTableQueryInterval, TimeUnit.SECONDS);
         }

         AtomicBoolean noMoreDataAwaitingExecution = new AtomicBoolean(false);

         while(!((PushSource.Context)this.getContext()).isStopped()) {
            this.checkWorkerStatus(completionService);
            boolean shouldGenerate = this.tableOrderProvider.shouldGenerateNoMoreDataEvent();
            if (shouldGenerate) {
               int delay = this.commonSourceConfigBean.noMoreDataEventDelay;
               if (delay > 0) {
                  if (this.executorServiceForNoMoreDataDelay == null) {
                     this.executorServiceForNoMoreDataDelay = Executors.newSingleThreadScheduledExecutor();
                  }

                  if (noMoreDataAwaitingExecution.get()) {
                     LOG.debug("Event no-more-data already scheduled to be generated, ignoring request");
                  } else {
                     LOG.debug("Scheduling no-more-data event with {} seconds delay", delay);
                     this.executorServiceForNoMoreDataDelay.schedule(() -> {
                        try {
                           LOG.debug("Generating and processing no-more-data event");
                           this.jdbcUtil.generateNoMoreDataEvent((PushSource.Context)this.getContext());
                        } finally {
                           LOG.debug("Event no-more-data successfully generated and processed");
                           noMoreDataAwaitingExecution.set(false);
                        }

                     }, (long)delay, TimeUnit.SECONDS);
                  }
               } else {
                  this.jdbcUtil.generateNoMoreDataEvent((PushSource.Context)this.getContext());
               }
            }

            this.checkRunnablesSQLErrors();

            try {
               Thread.sleep(100L);
            } catch (InterruptedException var17) {
               LOG.debug("Interrupted wait");
            }
         }

         Iterator var20 = allFutures.iterator();

         while(var20.hasNext()) {
            Future future = (Future)var20.next();

            try {
               future.get();
            } catch (ExecutionException var15) {
               LOG.error("ExecutionException when attempting to wait for all table JDBC runnables to complete, after context was stopped: {}", var15.getMessage(), var15);
            } catch (InterruptedException var16) {
               LOG.error("InterruptedException when attempting to wait for all table JDBC runnables to complete, after context was stopped: {}", var16.getMessage(), var16);
               Thread.currentThread().interrupt();
            }
         }
      } finally {
         this.runnables.clear();
         if (this.shutdownExecutorIfNeeded()) {
            Thread.currentThread().interrupt();
         }

      }

   }

   @VisibleForTesting
   protected JdbcRunnableBuilder createJdbcRunnableBuilder() {
      return new JdbcRunnableBuilder();
   }

   private void checkWorkerStatus(ExecutorCompletionService completionService) throws StageException {
      Future future = completionService.poll();
      if (future != null) {
         try {
            future.get();
         } catch (InterruptedException var7) {
            LOG.error("Thread interrupted", var7);
         } catch (ExecutionException var8) {
            Throwable cause = Throwables.getRootCause(var8);
            if (cause != null && cause instanceof StageException) {
               throw (StageException)cause;
            }

            if (cause instanceof SQLException) {
               ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause);
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(cause);
               LOG.error(ErrorLogFormatter.formatException(errorCode, (Exception)cause, new Object[]{errorInformation}));
               throw new StageException(errorCode, new Object[]{errorInformation, cause});
            }

            LOG.error("Internal Error", var8);
            throw new StageException(JdbcErrors.JDBC_67, new Object[]{var8.toString(), var8});
         }
      }

   }

   protected void checkRunnablesSQLErrors() {
   }

   public List getRunnables() {
      return this.runnables;
   }

   public void destroy() {
      boolean interrupted = this.shutdownExecutorIfNeeded();
      this.toBeInvalidatedThreadCaches.forEach(Cache::invalidateAll);
      Optional.ofNullable(this.connectionManager).ifPresent(ConnectionManager::closeAll);
      this.jdbcUtil.closeQuietly(this.hikariDataSource);
      if (interrupted) {
         Thread.currentThread().interrupt();
      }

   }

   private synchronized boolean shutdownExecutorIfNeeded() {
      AtomicBoolean interrupted = new AtomicBoolean(false);
      Optional.ofNullable(this.executorService).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down executor service");
            executor.shutdown();

            try {
               this.executorService.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
            } catch (InterruptedException var4) {
               LOG.warn("Shutdown interrupted");
               interrupted.set(true);
            }

            this.executorService = null;
         }

      });
      Optional.ofNullable(this.executorServiceForNoMoreDataDelay).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down no more data delay executor service");
            executor.shutdown();

            try {
               this.executorServiceForNoMoreDataDelay.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
            } catch (InterruptedException var4) {
               LOG.warn("Shutdown Data Delay Executor interrupted");
               interrupted.set(true);
            }
         }

         this.executorServiceForNoMoreDataDelay = null;
      });
      return interrupted.get();
   }

   public Map<String, String> getOffsets() {
      return this.offsets;
   }

   protected Map getAllTableContexts() {
      return this.allTableContexts;
   }

   protected MultithreadedTableProvider getTableOrderProvider() {
      return this.tableOrderProvider;
   }

   protected abstract void handleLastOffset(Map var1) throws StageException;

   protected abstract void validateTableJdbcConfigBean(PushSource.Context var1, DatabaseVendor var2, List var3);

   protected abstract Map listTablesForConfig(PushSource.Context var1, List var2, ConnectionManager var3) throws SQLException, StageException;

   protected abstract CacheLoader getTableReadContextCache(ConnectionManager var1, Map var2);

   public void updateMaxOffsetsForTable(TableContext tableContext) {
      try {
         tableContext.updateOffsetColumnToMaxValues(JdbcUtil.getMaximumOffsetValues(tableContext.getVendor(), this.connectionManager.getConnection(), tableContext.getSchema(), tableContext.getTableName(), tableContext.getQuoteChar(), tableContext.getOffsetColumns()));
      } catch (SQLException var3) {
         if (!var3.getMessage().contains(String.format("Invalid column name '%s'", "SYS_CHANGE_VERSION"))) {
            LOG.error("SQLException attempting to update max offsets for TableContext {}: {}", new Object[]{tableContext, var3.getMessage(), var3});
         }
      }

   }

   private void publishLineageEvent(ConnectionManager connectionManager) throws SQLException {
      Iterator var2 = this.allTableContexts.values().iterator();

      while(var2.hasNext()) {
         TableContext table = (TableContext)var2.next();
         LineageEvent event = ((PushSource.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
         event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.JDBC.name());
         event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.getInfo().getLabel());
         event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.hikariConfigBean.getConnectionString());
         Map props = new HashMap();
         props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.TABLE.getLabel());
         props.put(LineageEventKeyType.LEVEL_1.getLabel(), table.getVendorName());
         props.put(LineageEventKeyType.LEVEL_2.getLabel(), table.getSchema());
         props.put(LineageEventKeyType.LEVEL_3.getLabel(), table.getTableName());
         event.setProperties(props);
         List columnsList = new ArrayList();
         Iterator var7 = table.getColumnToType().entrySet().iterator();

         while(var7.hasNext()) {
            Map.Entry columnToType = (Map.Entry)var7.next();
            Map prop = new HashMap();
            prop.put(LineageEventKeyType.FIELD_NAME.getLabel(), new ExtendedPropertyValueString((String)columnToType.getKey()));
            prop.put(LineageEventKeyType.FIELD_TYPE.getLabel(), new ExtendedPropertyValueString(TableContextUtil.nameForType(table.getVendor(), (Integer)columnToType.getValue())));
            columnsList.add(prop);
         }

         Map extendedProperties = new HashMap();
         extendedProperties.put(LineageEventKeyType.FIELDS.getLabel(), new ExtendedPropertyValueList(columnsList));
         event.setExtendedProperties(extendedProperties);
         ((PushSource.Context)this.getContext()).publishLineageEvent(event);
      }

   }

   class TableSpooler implements Runnable {
      public void run() {
         Thread.currentThread().setName("JDBC Multithread Fetch Tables");

         try {
            AbstractTableJdbcSource.this.getTables(AbstractTableJdbcSource.this.getContext(), new ArrayList(), AbstractTableJdbcSource.this.connectionManager);
         } catch (SQLException | StageException var2) {
            AbstractTableJdbcSource.LOG.error("Exception thrown during fetching tables from metada", var2);
            throw new RuntimeException(var2);
         }
      }
   }
}
