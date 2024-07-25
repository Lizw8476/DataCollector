package com.streamsets.pipeline.stage.processor.jdbclookup;

import com.google.common.base.Throwables;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.jdbc.DataType;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcFieldColumnMapping;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;
import com.streamsets.pipeline.stage.processor.kv.LookupUtils;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcLookupProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcLookupProcessor.class);
   public static final String DATE_FORMAT = "yyyy/MM/dd";
   public static final String DATETIME_FORMAT = "yyyy/MM/dd HH:mm:ss";
   static final DateTimeFormatter DATE_FORMATTER = DateTimeFormat.forPattern("yyyy/MM/dd");
   static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormat.forPattern("yyyy/MM/dd HH:mm:ss");
   private static final String HIKARI_CONNECTION_CONFIG_PREFIX = "hikariConfigBean.connection.";
   private static final String CONNECTION_STRING = "hikariConfigBean.connection.connectionString";
   private static final String STAGE_CONFIG_PREFIX = "jdbcLookupProcessorConfigBean.";
   private static final String COLUMN_MAPPINGS_CONFIG = "jdbcLookupProcessorConfigBean.columnMappings";
   private static final String QUERY_CONFIG = "jdbcLookupProcessorConfigBean.query";
   private static final String GET_COLUMNS_QUERY = "SELECT column_name FROM information_schema.columns;";
   private static final String GET_COLUMNS_QUERY_ORACLE = "SELECT COLUMN_NAME FROM DBA_TAB_COLS";
   private static final String SQL_QUERY_SELECT_CLAUSE = "SELECT";
   private static final String SQL_QUERY_FROM_CLAUSE = "FROM";
   private static final String SQL_QUERY_WHERE_CLAUSE = "WHERE";
   private final CacheConfig cacheConfig;
   private ELEval queryEval;
   private final String query;
   private final boolean validateColumnMappings;
   private final List columnMappings;
   private final MultipleValuesBehavior multipleValuesBehavior;
   private final int maxClobSize;
   private final int maxBlobSize;
   private final HikariPoolConfigBean hikariConfigBean;
   private ErrorRecordHandler errorRecordHandler;
   private HikariDataSource dataSource = null;
   private Map columnsToFields = new HashMap();
   private Map columnsToDefaults = new HashMap();
   private Map columnsToTypes = new HashMap();
   private LoadingCache cache;
   private Optional defaultValue;
   private CacheCleaner cacheCleaner;
   private final MissingValuesBehavior missingValuesBehavior;
   private final UnknownTypeAction unknownTypeAction;
   private ExecutorService generationExecutor;
   private int preprocessThreads = 0;
   private JdbcUtil jdbcUtil;

   public JdbcLookupProcessor(String query, Boolean validateColumnMappings, List columnMappings, MultipleValuesBehavior multipleValuesBehavior, MissingValuesBehavior missingValuesBehavior, UnknownTypeAction unknownTypeAction, int maxClobSize, int maxBlobSize, HikariPoolConfigBean hikariConfigBean, CacheConfig cacheConfig) {
      this.query = query;
      this.validateColumnMappings = validateColumnMappings;
      this.columnMappings = columnMappings;
      this.multipleValuesBehavior = multipleValuesBehavior;
      this.missingValuesBehavior = missingValuesBehavior;
      this.unknownTypeAction = unknownTypeAction;
      this.maxClobSize = maxClobSize;
      this.maxBlobSize = maxBlobSize;
      this.hikariConfigBean = hikariConfigBean;
      this.cacheConfig = cacheConfig;
   }

   protected List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.jdbcUtil = UtilsProvider.getJdbcUtil();
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      Processor.Context context = (Processor.Context)this.getContext();
      this.queryEval = ((Processor.Context)this.getContext()).createELEval("query");
      issues.addAll(this.hikariConfigBean.validateConfigs(context));
      if (context.getRunnerId() == 0) {
         if (issues.isEmpty() && null == this.dataSource) {
            try {
               this.dataSource = this.jdbcUtil.createDataSourceForRead(this.hikariConfigBean);
               context.getStageRunnerSharedMap().put("jdbcLookupProcessor.dataSource", this.dataSource);
            } catch (StageException var10) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var10.getErrorCode(), var10.getParams()));
            }
         }
      } else {
         this.dataSource = (HikariDataSource)context.getStageRunnerSharedMap().get("jdbcLookupProcessor.dataSource");
      }

      if (issues.isEmpty()) {
         this.defaultValue = this.calculateDefault(context, issues);
      }

      if (issues.isEmpty()) {
         this.validateSQLQuery(context, issues);
      }

      if (issues.isEmpty() && this.validateColumnMappings && !this.columnsToFields.isEmpty()) {
         try {
            Connection validationConnection = this.dataSource.getConnection();

            try {
               Statement statement = validationConnection.createStatement();

               try {
                  List columnNamesFromDb = this.getColumnsFromDatabase(issues, context, statement);
                  if (issues.isEmpty()) {
                     Iterator var6 = this.columnsToFields.keySet().iterator();

                     while(var6.hasNext()) {
                        String columnName = (String)var6.next();
                        if (!columnNamesFromDb.contains(columnName)) {
                           issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.columnMappings", JdbcInitErrors.JDBC_INIT_33, new Object[]{columnName}));
                        }
                     }
                  }
               } catch (Throwable var11) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var9) {
                        var11.addSuppressed(var9);
                     }
                  }

                  throw var11;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var12) {
               if (validationConnection != null) {
                  try {
                     validationConnection.close();
                  } catch (Throwable var8) {
                     var12.addSuppressed(var8);
                  }
               }

               throw var12;
            }

            if (validationConnection != null) {
               validationConnection.close();
            }
         } catch (SQLException var13) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var13);
            ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var13);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var13, new Object[]{errorInformation}));
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", errorCode, new Object[]{errorInformation, var13}));
         }
      }

      if (issues.isEmpty()) {
         this.cache = this.buildCache();
         this.cacheCleaner = new CacheCleaner(this.cache, "JdbcLookupProcessor", 600000L);
         if (this.cacheConfig.enabled) {
            this.preprocessThreads = Math.min(this.hikariConfigBean.minIdle, Runtime.getRuntime().availableProcessors() - 1);
            this.preprocessThreads = Math.max(this.preprocessThreads, 1);
         }
      }

      if (context.getRunnerId() == 0) {
         if (issues.isEmpty() && this.generationExecutor == null) {
            this.generationExecutor = new SafeScheduledExecutorService(this.hikariConfigBean.maximumPoolSize, "JDBC Lookup Cache Warmer");
            context.getStageRunnerSharedMap().put("jdbcLookupProcessor.generationExecutor", this.generationExecutor);
         }
      } else {
         this.generationExecutor = (SafeScheduledExecutorService)context.getStageRunnerSharedMap().get("jdbcLookupProcessor.generationExecutor");
      }

      return issues;
   }

   private Optional calculateDefault(Processor.Context context, List issues) {
      Iterator var3 = this.columnMappings.iterator();

      while(var3.hasNext()) {
         JdbcFieldColumnMapping mapping = (JdbcFieldColumnMapping)var3.next();
         LOG.debug("Mapping field {} to column {}", mapping.field, mapping.columnName);
         this.columnsToFields.put(mapping.columnName, mapping.field);
         if (!StringUtils.isEmpty(mapping.defaultValue) && mapping.dataType == DataType.USE_COLUMN_TYPE) {
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.columnMappings", JdbcInitErrors.JDBC_INIT_18, new Object[]{mapping.field}));
         }

         this.columnsToDefaults.put(mapping.columnName, mapping.defaultValue);
         this.columnsToTypes.put(mapping.columnName, mapping.dataType);
         if (mapping.dataType == DataType.DATE) {
            try {
               DATE_FORMATTER.parseDateTime(mapping.defaultValue);
            } catch (IllegalArgumentException var11) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.columnMappings", JdbcInitErrors.JDBC_INIT_19, new Object[]{mapping.field, var11.toString()}));
            }
         } else if (mapping.dataType == DataType.DATETIME) {
            try {
               DATETIME_FORMATTER.parseDateTime(mapping.defaultValue);
            } catch (IllegalArgumentException var10) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.columnMappings", JdbcInitErrors.JDBC_INIT_20, new Object[]{mapping.field, var10.toString()}));
            }
         }
      }

      if (!issues.isEmpty()) {
         return Optional.empty();
      } else {
         Map defaultValues = new HashMap();
         Iterator var14 = this.columnsToFields.keySet().iterator();

         while(true) {
            String column;
            String defaultValue;
            DataType dataType;
            do {
               if (!var14.hasNext()) {
                  return defaultValues.isEmpty() ? Optional.empty() : Optional.of(ImmutableList.of(defaultValues));
               }

               column = (String)var14.next();
               defaultValue = (String)this.columnsToDefaults.get(column);
               dataType = (DataType)this.columnsToTypes.get(column);
            } while(dataType == DataType.USE_COLUMN_TYPE);

            try {
               Field field;
               if (dataType == DataType.DATE) {
                  field = Field.createDate(DATE_FORMATTER.parseDateTime(defaultValue).toDate());
               } else if (dataType == DataType.DATETIME) {
                  field = Field.createDatetime(DATETIME_FORMATTER.parseDateTime(defaultValue).toDate());
               } else {
                  field = Field.create(Type.valueOf(((DataType)this.columnsToTypes.get(column)).getLabel()), defaultValue);
               }

               defaultValues.put(column, field);
            } catch (IllegalArgumentException var12) {
               if (defaultValue.isEmpty()) {
                  LOG.info("Default value for column '{}' is empty. Parameter 'Missing Values Behavior' applies when DB returns no rows", column);
               } else {
                  LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_41, var12, new Object[]{column, defaultValue, var12.getMessage()}));
                  issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.columnMappings", JdbcInitErrors.JDBC_INIT_41, new Object[]{column, defaultValue, var12.getMessage(), var12}));
               }
            }
         }
      }
   }

   private void validateSQLQuery(Processor.Context context, List issues) {
      String upperCaseQuery = this.query.toUpperCase();
      if (!upperCaseQuery.contains("SELECT")) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_58, new Object[]{"SELECT"}));
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.query", JdbcInitErrors.JDBC_INIT_58, new Object[]{"SELECT"}));
      }

      if (!upperCaseQuery.contains("FROM")) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_58, new Object[]{"FROM"}));
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.query", JdbcInitErrors.JDBC_INIT_58, new Object[]{"FROM"}));
      }

      if (!upperCaseQuery.contains("WHERE")) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_58, new Object[]{"WHERE"}));
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.query", JdbcInitErrors.JDBC_INIT_58, new Object[]{"WHERE"}));
      }

   }

   public void destroy() {
      if (((Processor.Context)this.getContext()).getRunnerId() == 0) {
         if (this.generationExecutor != null) {
            this.generationExecutor.shutdown();

            try {
               if (!this.generationExecutor.awaitTermination(5L, TimeUnit.SECONDS)) {
                  this.generationExecutor.shutdownNow();
               }
            } catch (InterruptedException var2) {
               LOG.error("Interrupted while attempting to shutdown Generator Executor: ", var2);
               Thread.currentThread().interrupt();
            }
         }

         if (this.jdbcUtil != null) {
            this.jdbcUtil.closeQuietly(this.dataSource);
         }
      }

      super.destroy();
   }

   public void preprocess(Batch batch) throws StageException {
      Iterator it = batch.getRecords();
      List preparedQueries = new ArrayList();

      int recordNum;
      for(recordNum = 0; recordNum < this.preprocessThreads; ++recordNum) {
         preparedQueries.add(new ArrayList());
      }

      recordNum = 0;

      while(it.hasNext()) {
         Record record = (Record)it.next();
         ++recordNum;

         try {
            ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
            RecordEL.setRecordInContext(elVars, record);
            String preparedQuery = (String)this.queryEval.eval(elVars, this.query, String.class);
            ((List)preparedQueries.get((recordNum - 1) % this.preprocessThreads)).add(preparedQuery);
         } catch (ELEvalException var8) {
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_01, var8, new Object[]{this.query, var8.getMessage()}));
            throw new OnRecordErrorException(record, JdbcErrors.JDBC_01, new Object[]{this.query, var8.getMessage()});
         }
      }

      for(int i = 0; i < this.preprocessThreads; ++i) {
         List preparedQueriesPart = (List)preparedQueries.get(i);
         this.generationExecutor.submit(() -> {
            try {
               Iterator var2 = preparedQueriesPart.iterator();

               while(var2.hasNext()) {
                  String query = (String)var2.next();
                  this.cache.get(query);
               }
            } catch (Throwable var4) {
               LOG.error("Error while producing records", var4);
            }

         });
      }

   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (!batch.getRecords().hasNext() && this.cacheCleaner != null) {
         this.cacheCleaner.periodicCleanUp();
      }

      if (this.preprocessThreads > 0) {
         this.preprocess(batch);
      }

      super.process(batch, batchMaker);
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      try {
         ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(elVars, record);
         String preparedQuery = (String)this.queryEval.eval(elVars, this.query, String.class);
         Optional entry = (Optional)this.cache.get(preparedQuery);
         if (!entry.isPresent()) {
            switch (this.missingValuesBehavior) {
               case SEND_TO_ERROR:
                  LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_04, new Object[]{preparedQuery}));
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, JdbcErrors.JDBC_04, new Object[]{preparedQuery}));
                  break;
               case PASS_RECORD_ON:
                  batchMaker.addRecord(record);
                  break;
               default:
                  throw new IllegalStateException("Unknown missing value behavior: " + this.missingValuesBehavior);
            }
         } else {
            List values = (List)entry.get();
            switch (this.multipleValuesBehavior) {
               case FIRST_ONLY:
                  this.setFieldsInRecord(record, (Map)values.get(0));
                  batchMaker.addRecord(record);
                  break;
               case SPLIT_INTO_MULTIPLE_RECORDS:
                  int i = 0;
                  Iterator var14 = values.iterator();

                  while(var14.hasNext()) {
                     Map lookupItem = (Map)var14.next();
                     Record newRecord = ((Processor.Context)this.getContext()).cloneRecord(record, String.valueOf(i++));
                     this.setFieldsInRecord(newRecord, lookupItem);
                     batchMaker.addRecord(newRecord);
                  }

                  return;
               case ALL_AS_LIST:
                  Map<String, List<Field>> valuesMap = new HashMap();
                  Iterator var9 = values.iterator();

                  while(var9.hasNext()) {
                     Map<String, Field> lookupItem = (Map)var9.next();
                     lookupItem.forEach((k, v) -> {
                        if (valuesMap.get(k) == null) {
                           List<Field> lookupValue = new ArrayList();
                           valuesMap.put(k, lookupValue);
                        }

                        ((List)valuesMap.get(k)).add(v);
                     });
                  }

                  Map<String, Field> valueMap = new HashMap();
                  valuesMap.forEach((k, v) -> {
                     valueMap.put(k, Field.create(v));
                  });
                  this.setFieldsInRecord(record, valueMap);
                  batchMaker.addRecord(record);
                  break;
               default:
                  throw new IllegalStateException("Unknown multiple value behavior: " + this.multipleValuesBehavior);
            }
         }
      } catch (ELEvalException var11) {
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_01, var11, new Object[]{this.query, var11.getMessage()}));
         throw new OnRecordErrorException(record, JdbcErrors.JDBC_01, new Object[]{this.query, var11.getMessage()});
      } catch (ExecutionException | UncheckedExecutionException var12) {
         Throwables.propagateIfPossible(var12.getCause(), StageException.class);
         throw new IllegalStateException(var12);
      } catch (OnRecordErrorException var13) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var13.getErrorCode(), var13.getParams()));
      }

   }

   private List getColumnsFromDatabase(List issues, Processor.Context context, Statement statement) {
      String preparedQuery = "";
      List columnNamesFromDb = new ArrayList();

      try {
         String tableName = this.query.toLowerCase().split("from\\s*")[1];
         tableName = tableName.split("\\s*where")[0];
         ResultSet rs;
         if (tableName.matches("(\\$\\{)(.*?)(\\})")) {
            if (this.dataSource.getJdbcUrl().startsWith("jdbc:oracle")) {
               preparedQuery = "SELECT COLUMN_NAME FROM DBA_TAB_COLS";
            } else {
               preparedQuery = "SELECT column_name FROM information_schema.columns;";
            }

            rs = statement.executeQuery(preparedQuery);

            try {
               while(rs.next()) {
                  columnNamesFromDb.add(rs.getString(1));
               }
            } catch (Throwable var13) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var11) {
                     var13.addSuppressed(var11);
                  }
               }

               throw var13;
            }

            if (rs != null) {
               rs.close();
            }
         } else {
            statement.setFetchSize(1);
            statement.setMaxRows(1);
            preparedQuery = this.query.replaceAll("(\\$\\{)(.*?)(\\})", "0");
            rs = statement.executeQuery(preparedQuery);

            try {
               ResultSetMetaData rsmd = rs.getMetaData();

               for(int i = 1; i <= rsmd.getColumnCount(); ++i) {
                  columnNamesFromDb.add(rsmd.getColumnLabel(i));
               }
            } catch (Throwable var12) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var10) {
                     var12.addSuppressed(var10);
                  }
               }

               throw var12;
            }

            if (rs != null) {
               rs.close();
            }
         }
      } catch (SQLException var14) {
         String formattedError = ErrorInformationRetriever.retrieveErrorCause(var14);
         LOG.error(formattedError);
         LOG.debug(formattedError, var14);
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcLookupProcessorConfigBean.query", JdbcInitErrors.JDBC_INIT_34, new Object[]{preparedQuery, formattedError}));
      }

      return columnNamesFromDb;
   }

   private void setFieldsInRecord(Record record, Map fields) {
      String fieldPath;
      Field field;
      for(Iterator var3 = fields.entrySet().iterator(); var3.hasNext(); record.set(fieldPath, field)) {
         Map.Entry entry = (Map.Entry)var3.next();
         String columnName = (String)entry.getKey();
         fieldPath = (String)this.columnsToFields.get(columnName);
         field = (Field)entry.getValue();
         if (fieldPath == null) {
            Field root = record.get();
            switch (root.getType()) {
               case LIST:
                  fieldPath = "[" + root.getValueAsList().size() + "]";
                  Map cell = new HashMap();
                  cell.put("header", Field.create(columnName));
                  cell.put("value", field);
                  field = Field.create(cell);
                  break;
               case LIST_MAP:
               case MAP:
                  fieldPath = "/" + columnName;
            }
         }
      }

   }

   private LoadingCache buildCache() {
      JdbcLookupLoader loader = new JdbcLookupLoader(this.getContext(), this.dataSource, this.columnsToTypes, this.maxClobSize, this.maxBlobSize, this.errorRecordHandler, this.hikariConfigBean.getVendor(), this.unknownTypeAction);
      return LookupUtils.buildCache(loader, this.cacheConfig, this.defaultValue);
   }
}
