package com.streamsets.pipeline.stage.processor.jdbctee;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.ConnectionPropertyBean;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JDBCOperationType;
import com.streamsets.pipeline.lib.jdbc.JdbcBaseRecordWriter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcRecordReaderWriterFactory;
import com.streamsets.pipeline.lib.jdbc.JdbcRecordWriter;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.RecordReaderWriterType;
import com.streamsets.pipeline.lib.jdbc.SQLServerErrors;
import com.streamsets.pipeline.lib.jdbc.SchemaAndTable;
import com.streamsets.pipeline.lib.jdbc.SchemaTableClassifier;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.operation.ChangeLogFormat;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTeeProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTeeProcessor.class);
   private static final String HIKARI_CONNECTION_CONFIG_PREFIX = "hikariConfigBean.connection.";
   private static final String CONNECTION_STRING_PARAM = "hikariConfigBean.connection.connectionString";
   private static final String STAGE_CONFIG_PREFIX = "jdbcTeeProcessorConfigBean.";
   private static final String MULTI_ROW_OP_PARAM = "useMultiRowOp";
   private static final String CUSTOM_MAPPINGS_PARAM = "customMappings";
   private final boolean rollbackOnError;
   private final boolean useMultiRowOp;
   private final int maxPrepStmtParameters;
   private final String schema;
   private final String tableNameTemplate;
   private final List customMappings;
   private final List generatedColumnMappings;
   private final boolean caseSensitive;
   private final boolean dynamicSchemaName;
   private final boolean dynamicTableName;
   private final ChangeLogFormat changeLogFormat;
   private final HikariPoolConfigBean hikariConfigBean;
   private final CacheCleaner cacheCleaner;
   private final JdbcUtil jdbcUtil = UtilsProvider.getJdbcUtil();
   private ErrorRecordHandler errorRecordHandler;
   private HikariDataSource dataSource = null;
   private JDBCOperationType defaultOperation;
   private UnsupportedOperationAction unsupportedAction;
   protected SchemaTableClassifier schemaTableClassifier = null;
   protected boolean useLegacyZonedDatetimeFormatMySQL;
   protected LoadingCache recordWriters;

   public JdbcTeeProcessor(String schema, String tableNameTemplate, List customMappings, List generatedColumnMappings, boolean caseSensitive, boolean rollbackOnError, boolean useMultiRowOp, int maxPrepStmtParameters, ChangeLogFormat changeLogFormat, HikariPoolConfigBean hikariConfigBean, JDBCOperationType defaultOp, UnsupportedOperationAction unsupportedAction) {
      this.schema = schema;
      this.tableNameTemplate = tableNameTemplate;
      this.customMappings = customMappings;
      this.generatedColumnMappings = generatedColumnMappings;
      this.caseSensitive = caseSensitive;
      this.rollbackOnError = rollbackOnError;
      this.useMultiRowOp = useMultiRowOp;
      this.maxPrepStmtParameters = maxPrepStmtParameters;
      this.changeLogFormat = changeLogFormat;
      this.hikariConfigBean = hikariConfigBean;
      this.defaultOperation = defaultOp;
      this.unsupportedAction = unsupportedAction;
      this.dynamicSchemaName = this.jdbcUtil.isElString(schema);
      this.dynamicTableName = this.jdbcUtil.isElString(tableNameTemplate);
      this.useLegacyZonedDatetimeFormatMySQL = false;
      CacheBuilder cacheBuilder = CacheBuilder.newBuilder().maximumSize(500L).expireAfterAccess(1L, TimeUnit.HOURS).removalListener((removal) -> {
         ((JdbcRecordWriter)removal.getValue()).deinit();
      });
      if (LOG.isDebugEnabled()) {
         cacheBuilder.recordStats();
      }

      this.recordWriters = cacheBuilder.build(new RecordWriterLoader());
      this.cacheCleaner = new CacheCleaner(this.recordWriters, "JdbcTeeProcessor", 600000L);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      Processor.Context context = (Processor.Context)this.getContext();
      DatabaseVendor databaseVendor = DatabaseVendor.forUrl(this.hikariConfigBean.getConnectionString());
      if (databaseVendor == DatabaseVendor.MYSQL) {
         ConnectionPropertyBean connectionPropertyBean = this.hikariConfigBean.getConnectionPropertyBeanByKey("useLegacyZonedDatetime");
         this.useLegacyZonedDatetimeFormatMySQL = connectionPropertyBean != null && Boolean.parseBoolean(connectionPropertyBean.value.get());
         this.hikariConfigBean.removePropertyOnHikariConfigBeanDriverProperty("useLegacyZonedDatetime");
      }

      issues.addAll(this.hikariConfigBean.validateConfigs(context));
      if (this.hikariConfigBean.getConnectionString().toLowerCase().startsWith("jdbc:sqlserver") && this.useMultiRowOp) {
         LOG.error(ErrorLogFormatter.formatError(SQLServerErrors.SQL_SERVER_INIT_01, new Object[0]));
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "jdbcTeeProcessorConfigBean.useMultiRowOp", SQLServerErrors.SQL_SERVER_INIT_01, new Object[0]));
      }

      if (this.dynamicSchemaName || this.dynamicTableName) {
         this.schemaTableClassifier = new SchemaTableClassifier(this.schema, this.tableNameTemplate, context);
      }

      ELUtils.validateExpression(this.schema, context, Groups.JDBC.getLabel(), "jdbcTeeProcessorConfigBean.schema", JdbcInitErrors.JDBC_INIT_37, issues);
      ELUtils.validateExpression(this.tableNameTemplate, context, Groups.JDBC.getLabel(), "jdbcTeeProcessorConfigBean.tableNameTemplate", JdbcInitErrors.JDBC_INIT_10, issues);
      if (issues.isEmpty() && null == this.dataSource) {
         String errorInfo;
         try {
            this.dataSource = this.jdbcUtil.createDataSourceForWrite(this.hikariConfigBean, this.schema, this.tableNameTemplate, "jdbcTeeProcessorConfigBean.schema", "jdbcTeeProcessorConfigBean.tableNameTemplate", this.caseSensitive, issues, this.customMappings, "jdbcTeeProcessorConfigBean.customMappings", context, false);
         } catch (StageException var7) {
            LOG.error("Could not connect to data source", var7);
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var7.getErrorCode(), var7.getParams()));
         } catch (SQLException var8) {
            errorInfo = ErrorInformationRetriever.retrieveErrorCause(var8);
            ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var8);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var8, new Object[]{errorInfo}));
            issues.add(((Processor.Context)this.getContext()).createConfigIssue("JDBC", "hikariConfigBean.connection.connectionString", errorCode, new Object[]{errorInfo, var8}));
         } catch (RuntimeException var9) {
            errorInfo = ErrorInformationRetriever.retrieveErrorCause(var9);
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_00, var9, new Object[]{errorInfo}));
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", JdbcErrors.JDBC_00, new Object[]{errorInfo}));
         }
      }

      return issues;
   }

   public void destroy() {
      this.recordWriters.invalidateAll();
      this.jdbcUtil.closeQuietly(this.dataSource);
      super.destroy();
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      } else {
         boolean perRecord = false;
         if (this.hikariConfigBean.getConnectionString().toLowerCase().startsWith("jdbc:sqlserver")) {
            perRecord = true;
         }

         if (!this.dynamicSchemaName && !this.dynamicTableName) {
            SchemaAndTable key = new SchemaAndTable(this.schema, this.tableNameTemplate);
            this.jdbcUtil.write((Iterator)batch.getRecords(), (Object)key, this.recordWriters, this.errorRecordHandler, perRecord);
         } else {
            this.jdbcUtil.write(batch, this.schemaTableClassifier, this.recordWriters, this.errorRecordHandler, perRecord);
         }

         Iterator it = batch.getRecords();

         while(it.hasNext()) {
            batchMaker.addRecord((Record)it.next());
         }

      }
   }

   class RecordWriterLoader extends CacheLoader<SchemaAndTable, JdbcRecordWriter> {
      public JdbcRecordWriter load(SchemaAndTable key) throws Exception {
         JdbcBaseRecordWriter jdbcBaseRecordWriter = (JdbcBaseRecordWriter)JdbcRecordReaderWriterFactory.createJdbcRecordWriter(JdbcTeeProcessor.this.hikariConfigBean.getConnectionString(), JdbcTeeProcessor.this.dataSource, key.getSchemaName(), key.getTableName(), JdbcTeeProcessor.this.customMappings, JdbcTeeProcessor.this.generatedColumnMappings, JdbcTeeProcessor.this.rollbackOnError, JdbcTeeProcessor.this.useMultiRowOp, JdbcTeeProcessor.this.maxPrepStmtParameters, JdbcTeeProcessor.this.defaultOperation.getCode(), JdbcTeeProcessor.this.unsupportedAction, JdbcRecordReaderWriterFactory.createRecordReader(JdbcTeeProcessor.this.changeLogFormat), JdbcTeeProcessor.this.caseSensitive, Collections.emptyList(), RecordReaderWriterType.JDBC, JdbcTeeProcessor.this.getContext(), GenericSQLErrorCodeRetriever.getInstance());
         jdbcBaseRecordWriter.setUseLegacyZonedDatetimeFormatMySQL(JdbcTeeProcessor.this.useLegacyZonedDatetimeFormatMySQL);
         return jdbcBaseRecordWriter;
      }
   }
}
