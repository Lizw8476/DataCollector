package com.streamsets.pipeline.stage.destination.jdbc;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.ConnectionPropertyBean;
import com.streamsets.pipeline.lib.jdbc.DuplicateKeyAction;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JDBCOperationType;
import com.streamsets.pipeline.lib.jdbc.JdbcBaseRecordWriter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcRecordReaderWriterFactory;
import com.streamsets.pipeline.lib.jdbc.JdbcRecordWriter;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.RecordReaderWriterType;
import com.streamsets.pipeline.lib.jdbc.SchemaAndTable;
import com.streamsets.pipeline.lib.jdbc.SchemaTableClassifier;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.operation.ChangeLogFormat;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTarget.class);
   private static final String HIKARI_CONNECTION_CONFIG_PREFIX = "hikariConfigBean.connection.";
   private static final String CONNECTION_STRING_PARAM = "hikariConfigBean.connection.connectionString";
   private static final String STAGE_CONFIG_PREFIX = "jdbcTargetConfigBean.";
   private static final String COLUMN_NAMES_PARAM = "columnNames";
   protected final boolean rollbackOnError;
   protected final boolean useMultiRowOp;
   protected final int maxPrepStmtParameters;
   protected final String schemaNameTemplate;
   protected final String tableNameTemplate;
   protected SchemaTableClassifier schemaTableClassifier;
   protected final List customMappings;
   protected final boolean caseSensitive;
   protected final boolean dynamicSchemaName;
   protected final boolean dynamicTableName;
   protected final List customDataSqlStateCodes;
   protected final ChangeLogFormat changeLogFormat;
   protected final HikariPoolConfigBean hikariConfigBean;
   protected CacheCleaner cacheCleaner;
   protected ErrorRecordHandler errorRecordHandler;
   protected HikariDataSource dataSource;
   protected final int defaultOpCode;
   protected final UnsupportedOperationAction unsupportedAction;
   protected final DuplicateKeyAction duplicateKeyAction;
   protected final JdbcUtil jdbcUtil;
   protected boolean tableAutoCreate;
   protected boolean useLegacyZonedDatetimeFormatMySQL;
   protected final RecordReaderWriterType recordReaderWriterType;
   protected LoadingCache recordWriters;

   public JdbcTarget(String schemaNameTemplate, String tableNameTemplate, List customMappings, boolean caseSensitive, boolean rollbackOnError, boolean useMultiRowOp, int maxPrepStmtParameters, ChangeLogFormat changeLogFormat, JDBCOperationType defaultOperation, UnsupportedOperationAction unsupportedAction, HikariPoolConfigBean hikariConfigBean, List customDataSqlStateCodes, RecordReaderWriterType recordReaderWriterType) {
      this(schemaNameTemplate, tableNameTemplate, customMappings, caseSensitive, rollbackOnError, useMultiRowOp, maxPrepStmtParameters, changeLogFormat, defaultOperation.getCode(), unsupportedAction, null, hikariConfigBean, customDataSqlStateCodes, recordReaderWriterType);
   }

   public JdbcTarget(String schemaNameTemplate, String tableNameTemplate, List customMappings, boolean caseSensitive, boolean rollbackOnError, boolean useMultiRowOp, int maxPrepStmtParameters, ChangeLogFormat changeLogFormat, int defaultOpCode, UnsupportedOperationAction unsupportedAction, DuplicateKeyAction duplicateKeyAction, HikariPoolConfigBean hikariConfigBean, List customDataSqlStateCodes, RecordReaderWriterType recordReaderWriterType) {
      this.schemaTableClassifier = null;
      this.dataSource = null;
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
      this.schemaNameTemplate = schemaNameTemplate;
      this.tableNameTemplate = tableNameTemplate;
      this.customMappings = customMappings;
      this.caseSensitive = caseSensitive;
      this.rollbackOnError = rollbackOnError;
      this.useMultiRowOp = useMultiRowOp;
      this.maxPrepStmtParameters = maxPrepStmtParameters;
      this.changeLogFormat = changeLogFormat;
      this.defaultOpCode = defaultOpCode;
      this.unsupportedAction = unsupportedAction;
      this.duplicateKeyAction = duplicateKeyAction;
      this.hikariConfigBean = hikariConfigBean;
      this.dynamicTableName = this.jdbcUtil.isElString(tableNameTemplate);
      this.dynamicSchemaName = this.jdbcUtil.isElString(schemaNameTemplate);
      this.customDataSqlStateCodes = customDataSqlStateCodes;
      this.tableAutoCreate = false;
      this.useLegacyZonedDatetimeFormatMySQL = false;
      this.recordReaderWriterType = recordReaderWriterType;
      CacheBuilder cacheBuilder = CacheBuilder.newBuilder().maximumSize(500L).expireAfterAccess(1L, TimeUnit.HOURS).removalListener((removal) -> {
         ((JdbcRecordWriter)removal.getValue()).deinit();
      });
      if (LOG.isDebugEnabled()) {
         cacheBuilder.recordStats();
      }

      this.recordWriters = cacheBuilder.build(new RecordWriterLoader());
      this.cacheCleaner = new CacheCleaner(this.recordWriters, "JdbcTarget", 600000L);
   }

   protected List init() {
      List issues = super.init();
      Target.Context context = (Target.Context)this.getContext();
      DatabaseVendor databaseVendor = DatabaseVendor.forUrl(this.hikariConfigBean.getConnectionString());
      if (databaseVendor == DatabaseVendor.MYSQL) {
         ConnectionPropertyBean connectionPropertyBean = this.hikariConfigBean.getConnectionPropertyBeanByKey("useLegacyZonedDatetime");
         this.useLegacyZonedDatetimeFormatMySQL = connectionPropertyBean != null && Boolean.parseBoolean(connectionPropertyBean.value.get());
         this.hikariConfigBean.removePropertyOnHikariConfigBeanDriverProperty("useLegacyZonedDatetime");
      }

      issues.addAll(this.hikariConfigBean.validateConfigs(context));
      this.errorRecordHandler = new DefaultErrorRecordHandler(context);
      if (this.dynamicSchemaName || this.dynamicTableName) {
         this.schemaTableClassifier = new SchemaTableClassifier(this.schemaNameTemplate, this.tableNameTemplate, context);
      }

      ELUtils.validateExpression(this.schemaNameTemplate, context, Groups.JDBC.getLabel(), "schema", JdbcInitErrors.JDBC_INIT_37, issues);
      ELUtils.validateExpression(this.tableNameTemplate, context, Groups.JDBC.getLabel(), "tableNameTemplate", JdbcInitErrors.JDBC_INIT_10, issues);
      if (this.useMultiRowOp && !this.hikariConfigBean.getVendor().getSupportsMultiRowInsert()) {
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcTargetConfigBean.useMultiRowInsert", JdbcInitErrors.JDBC_INIT_35, new Object[]{this.hikariConfigBean.getVendor().toString()}));
      }

      if (issues.isEmpty() && null == this.dataSource) {
         try {
            this.dataSource = this.jdbcUtil.createDataSourceForWrite(this.hikariConfigBean, this.schemaNameTemplate, this.tableNameTemplate, "jdbcTargetConfigBean.schema", "jdbcTargetConfigBean.tableNameTemplate", this.caseSensitive, issues, this.customMappings, "jdbcTargetConfigBean.columnNames", context, this.tableAutoCreate);
         } catch (StageException var7) {
            LOG.error("Could not connect to data source", var7);
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var7.getErrorCode(), var7.getParams()));
         } catch (SQLException var8) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
            ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var8);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var8, new Object[]{errorInformation}));
            issues.add(((Target.Context)this.getContext()).createConfigIssue("JDBC", "hikariConfigBean.connection.connectionString", errorCode, new Object[]{errorInformation, var8}));
         } catch (RuntimeException var9) {
            LOG.error("Could not connect to data source", var9);
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", JdbcErrors.JDBC_00, new Object[]{var9.toString()}));
         }
      }

      return issues;
   }

   public void destroy() {
      this.recordWriters.invalidateAll();
      if (null != this.dataSource) {
         this.dataSource.close();
      }

      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      this.write(batch, false);
   }

   protected void write(Batch batch, boolean perRecord) {
      if (!batch.getRecords().hasNext()) {
         this.cacheCleaner.periodicCleanUp();
      } else {
         if (!this.dynamicSchemaName && !this.dynamicTableName) {
            SchemaAndTable key = new SchemaAndTable(this.schemaNameTemplate, this.tableNameTemplate);
            this.jdbcUtil.write((Iterator)batch.getRecords(), (Object)key, this.recordWriters, this.errorRecordHandler, perRecord);
         } else {
            this.jdbcUtil.write(batch, this.schemaTableClassifier, this.recordWriters, this.errorRecordHandler, perRecord);
         }

      }
   }

   class RecordWriterLoader extends CacheLoader<SchemaAndTable, JdbcRecordWriter> {
      public JdbcRecordWriter load(SchemaAndTable key) throws Exception {
         JdbcBaseRecordWriter jdbcBaseRecordWriter = (JdbcBaseRecordWriter)JdbcRecordReaderWriterFactory.createJdbcRecordWriter(JdbcTarget.this.hikariConfigBean.getConnectionString(), JdbcTarget.this.dataSource, key.getSchemaName(), key.getTableName(), JdbcTarget.this.customMappings, JdbcTarget.this.rollbackOnError, JdbcTarget.this.useMultiRowOp, JdbcTarget.this.maxPrepStmtParameters, JdbcTarget.this.defaultOpCode, JdbcTarget.this.unsupportedAction, JdbcTarget.this.duplicateKeyAction, JdbcRecordReaderWriterFactory.createRecordReader(JdbcTarget.this.changeLogFormat), JdbcTarget.this.caseSensitive, JdbcTarget.this.customDataSqlStateCodes, JdbcTarget.this.recordReaderWriterType, JdbcTarget.this.getContext(), GenericSQLErrorCodeRetriever.getInstance());
         jdbcBaseRecordWriter.setUseLegacyZonedDatetimeFormatMySQL(JdbcTarget.this.useLegacyZonedDatetimeFormatMySQL);
         return jdbcBaseRecordWriter;
      }
   }
}
