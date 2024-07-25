package com.streamsets.pipeline.stage.processor.jdbcmetadata;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.RecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcMetastoreUtil;
import com.streamsets.pipeline.lib.jdbc.JdbcSchemaReader;
import com.streamsets.pipeline.lib.jdbc.JdbcStageCheckedException;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriterFactory;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcTypeInfo;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcMetadataProcessor extends RecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcMetadataProcessor.class);
   private static final String CONNECTION_STRING = "hikariConfigBean.connectionString";
   private static final String JDBC_SCHEMA = "schemaEL";
   private static final String JDBC_TABLE_NAME = "tableNameEL";
   private final String schemaEL;
   private final String tableNameEL;
   private final JdbcMetadataConfigBean conf;
   private final HikariPoolConfigBean hikariConfigBean;
   private final DecimalDefaultsConfig decimalDefaultsConfig;
   private LoadingCache tableCache;
   private JdbcMetadataProcessorELEvals elEvals = new JdbcMetadataProcessorELEvals();
   private ErrorRecordHandler errorRecordHandler;
   private HikariDataSource dataSource = null;
   private JdbcSchemaReader schemaReader;
   private JdbcSchemaWriter schemaWriter;
   private final JdbcUtil jdbcUtil;

   JdbcMetadataProcessor(JdbcMetadataConfigBean configBean) {
      this.conf = configBean;
      this.schemaEL = configBean.schemaEL;
      this.tableNameEL = configBean.tableNameEL;
      this.hikariConfigBean = configBean.hikariConfigBean;
      this.decimalDefaultsConfig = configBean.decimalDefaultsConfig;
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.elEvals.init(this.getContext());
      Processor.Context context = (Processor.Context)this.getContext();
      issues.addAll(this.hikariConfigBean.validateConfigs(context));
      if (issues.isEmpty() && null == this.dataSource) {
         try {
            this.dataSource = this.jdbcUtil.createDataSourceForWrite(this.hikariConfigBean, null, null, null, null, false, issues, Collections.emptyList(), null, this.getContext(), false);
         } catch (StageException var7) {
            LOG.error("Could not connect to data source", var7);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", var7.getErrorCode(), var7.getParams()));
         } catch (SQLException var8) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
            ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var8);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var8, new Object[]{errorInformation}));
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", errorCode, new Object[]{errorInformation, var8}));
         } catch (RuntimeException var9) {
            LOG.error("Could not connect to data source", var9);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", JdbcErrors.JDBC_00, new Object[]{var9.toString()}));
         }
      }

      if (issues.isEmpty()) {
         try {
            this.schemaWriter = JdbcSchemaWriterFactory.create(this.hikariConfigBean.getConnectionString(), this.dataSource);
         } catch (JdbcStageCheckedException var6) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", var6.getErrorCode(), var6.getParams()));
         }

         this.schemaReader = new JdbcSchemaReader(this.dataSource, this.schemaWriter);
         this.tableCache = CacheBuilder.newBuilder().maximumSize(50L).build(new CacheLoader<Pair, LinkedHashMap>() {
            public LinkedHashMap load(Pair pair) throws Exception {
               return JdbcMetadataProcessor.this.schemaReader.getTableSchema((String)pair.getLeft(), (String)pair.getRight(), GenericSQLErrorCodeRetriever.getInstance());
            }
         });
      }

      return issues;
   }

   public void destroy() {
      this.jdbcUtil.closeQuietly(this.dataSource);
      super.destroy();
   }

   protected void process(Record record, BatchMaker batchMaker) throws StageException {
      try {
         ELVars variables = ((Processor.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(variables, record);
         TimeEL.setCalendarInContext(variables, Calendar.getInstance());
         TimeNowEL.setTimeNowInContext(variables, new Date());
         String schema = this.schemaEL != null ? (String)this.elEvals.dbNameELEval.eval(variables, this.schemaEL, String.class) : null;
         if (StringUtils.isEmpty(schema)) {
            schema = null;
         }

         String tableName = (String)this.elEvals.tableNameELEval.eval(variables, this.tableNameEL, String.class);
         if (StringUtils.isEmpty(tableName)) {
            throw new JdbcStageCheckedException(JdbcErrors.JDBC_120, new Object[]{this.tableNameEL});
         }

         LinkedHashMap tableStructure = null;

         try {
            tableStructure = (LinkedHashMap)this.tableCache.get(Pair.of(schema, tableName));
         } catch (UncheckedExecutionException | ExecutionException var9) {
            if (var9.getCause() != null && var9.getCause() instanceof StageException) {
               StageException cause = (StageException)var9.getCause();
               throw new JdbcStageCheckedException(cause.getErrorCode(), cause.getParams());
            }

            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_203, var9, new Object[]{tableName, var9.getMessage()}));
            throw new JdbcStageCheckedException(JdbcErrors.JDBC_203, new Object[]{tableName, var9.getMessage(), var9});
         }

         if (!this.conf.omitConstraintsWhenCreatingTables) {
            if (tableStructure.isEmpty()) {
               this.jdbcUtil.setTableConstraintsToSchemaWriter(record, this.hikariConfigBean, this.schemaWriter, this.conf.queryOriginTable);
            } else {
               this.schemaWriter = ((JdbcTypeInfo)((Map.Entry)tableStructure.entrySet().stream().findFirst().get()).getValue()).getSchemaWriter();
            }
         }

         LinkedHashMap recordStructure = JdbcMetastoreUtil.convertRecordToJdbcType(record, this.decimalDefaultsConfig.precisionAttribute, this.decimalDefaultsConfig.scaleAttribute, this.schemaWriter, this.conf.lowercaseColumnNames);
         if (recordStructure.isEmpty()) {
            batchMaker.addRecord(record, new String[0]);
            return;
         }

         if (tableStructure.isEmpty()) {
            this.schemaWriter.createTable(schema, tableName, recordStructure);
            this.tableCache.put(Pair.of(schema, tableName), recordStructure);
         } else {
            LinkedHashMap columnDiff = JdbcMetastoreUtil.getDiff(tableStructure, recordStructure);
            if (!columnDiff.isEmpty()) {
               LOG.trace("Detected drift for table {} - new columns: {}", tableName, StringUtils.join(columnDiff.keySet(), ","));
               this.schemaWriter.alterTable(schema, tableName, columnDiff);
               tableStructure.putAll(columnDiff);
               this.tableCache.put(Pair.of(schema, tableName), tableStructure);
            }
         }

         batchMaker.addRecord(record, new String[0]);
      } catch (JdbcStageCheckedException var10) {
         LOG.error("Error happened when processing record", var10);
         LOG.trace("Record that caused the error: {}", record.toString());
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var10.getErrorCode(), var10.getParams()));
      }

   }

   private static class JdbcMetadataProcessorELEvals {
      private ELEval dbNameELEval;
      private ELEval tableNameELEval;

      private JdbcMetadataProcessorELEvals() {
      }

      public void init(Stage.Context context) {
         this.dbNameELEval = context.createELEval("schemaEL");
         this.tableNameELEval = context.createELEval("tableNameEL");
      }

      // $FF: synthetic method
      JdbcMetadataProcessorELEvals(Object x0) {
         this();
      }
   }
}
