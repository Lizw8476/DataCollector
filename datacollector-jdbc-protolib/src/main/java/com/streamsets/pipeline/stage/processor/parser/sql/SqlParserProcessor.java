package com.streamsets.pipeline.stage.processor.parser.sql;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.lib.jdbc.PrecisionAndScale;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.parser.sql.DateTimeColumnHandler;
import com.streamsets.pipeline.lib.jdbc.parser.sql.ParseUtil;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLListener;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLParseException;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLParser;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLParserErrors;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLParserUtils;
import com.streamsets.pipeline.lib.jdbc.parser.sql.TableMetadata;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnparseableEmptySQLException;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnparseableSQLException;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.SchemaAndTable;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.ColumnDescription;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.ExtendedColumnDescription;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.Pseudocolumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.TableDescription;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future.FutureWrapper;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.ZoneId;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.apache.commons.lang3.StringUtils;
import org.parboiled.Parboiled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SqlParserProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(SqlParserProcessor.class);
   public static final String INSERT = "INSERT";
   public static final String UPDATE = "UPDATE";
   public static final String DELETE = "DELETE";
   private static final String ORACLE_PSEUDOCOLUMNS = "oracle.pseudocolumn.";
   private static final String UNSUPPORTED_OPERATION = "Unsupported Operation: '{}'";
   private static final String SENDING_TO_ERROR_AS_CONFIGURED = ". Sending to error as configured";
   private static final String UNSUPPORTED_TO_ERR;
   private static final String DISCARDING_RECORD_AS_CONFIGURED = ". Discarding record as configured";
   private static final String UNSUPPORTED_DISCARD;
   private static final String UNSUPPORTED_SEND_TO_PIPELINE;
   private static final String TARGET_FIELD_PATH = "configBean.resultFieldPath";
   private static final String CONNECTION_STR = "configBean.hikariConfigBean.connection.connectionString";
   private static final String DATE_FORMAT_PATH = "configBean.dateFormat";
   private static final String LOCAL_TIMEZONE_FORMAT_PATH = "configBean.localDatetimeFormat";
   private static final String ZONED_DATETIME_FORMAT_PATH = "configBean.zonedDatetimeFormat";
   private static final long MAX_PARSE_WAIT = 1000L;
   private static final long MAX_PARSE_SLEEP = 50L;
   @VisibleForTesting
   static final String TABLE_METADATA_TABLE_SCHEMA_CONSTANT = "TABLE_SCHEMA";
   @VisibleForTesting
   static final String TABLE_METADATA_TABLE_NAME_CONSTANT = "TABLE_NAME";
   @VisibleForTesting
   static final String TABLE = "sql.table";
   private final SqlParserConfigBean configBean;
   private ErrorRecordHandler errorRecordHandler;
   private final SQLListener sqlListener;
   private final ThreadLocal sqlParser = ThreadLocal.withInitial(() -> {
      return (SQLParser)Parboiled.createParser(SQLParser.class, new Object[0]);
   });
   private HikariDataSource dataSource;
   @VisibleForTesting
   Connection connection;
   private DateTimeColumnHandler dateTimeColumnHandler;
   private final Map dateTimeColumns = new LinkedHashMap();
   private final Map decimalColumns = new LinkedHashMap();
   private final Map tableSchemas = new LinkedHashMap();
   private final Map tablePrimaryKeysSpecification = new HashMap();
   private final Map tablePrimaryKeysSpecificationJsonExtendedMap = new HashMap();
   private final Map tablePrimaryKeysSpecificationJsonBasicMap = new HashMap();
   private final Set warnedSchemaAndTableList = new HashSet();
   private final ParseTreeWalker parseTreeWalker = new ParseTreeWalker();
   private ExecutorService parsingExecutor;
   private final JdbcUtil jdbcUtil;

   SqlParserProcessor(SqlParserConfigBean configBean) {
      this.configBean = configBean;
      this.sqlListener = new SQLListener();
      if (configBean.caseSensitive) {
         this.sqlListener.setCaseSensitive();
      }

      this.jdbcUtil = UtilsProvider.getJdbcUtil();
   }

   public List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      if (!this.configBean.resultFieldPath.startsWith("/") && !this.configBean.resultFieldPath.startsWith("[")) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.PARSE.name(), "configBean.resultFieldPath", SQLParserErrors.SQL_PARSER_07, new Object[0]));
      }

      if (this.configBean.parseThreadPoolSize == 0) {
         this.parsingExecutor = Executors.newWorkStealingPool();
      } else {
         this.parsingExecutor = Executors.newWorkStealingPool(this.configBean.parseThreadPoolSize);
      }

      if (this.configBean.resolveSchema && issues.isEmpty()) {
         issues.addAll(this.configBean.hikariConfigBean.init(this.getContext()));
         if (issues.isEmpty() && this.connection == null) {
            try {
               this.dataSource = this.jdbcUtil.createDataSourceForRead(this.configBean.hikariConfigBean.getUnderlying());
               this.connection = this.dataSource.getConnection();
               this.connection.setAutoCommit(false);
            } catch (StageException var8) {
               LOG.error("Error while connecting to the DB", var8);
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "configBean.hikariConfigBean.connection.connectionString", var8.getErrorCode(), var8.getParams()));
               return issues;
            } catch (SQLException var9) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
               ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var9);
               LOG.error(ErrorLogFormatter.formatException(errorCode, var9, new Object[]{errorInformation}));
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "configBean.hikariConfigBean.connection.connectionString", errorCode, new Object[]{errorInformation}));
               return issues;
            }
         }
      }

      try {
         (new DateTimeFormatterBuilder()).parseLenient().appendPattern(this.configBean.dateFormat);
      } catch (IllegalArgumentException var7) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.PARSE.name(), "configBean.dateFormat", SQLParserErrors.SQL_PARSER_09, new Object[]{this.configBean.dateFormat, ErrorInformationRetriever.retrieveErrorCause(var7)}));
      }

      try {
         (new DateTimeFormatterBuilder()).parseLenient().appendPattern(this.configBean.localDatetimeFormat);
      } catch (IllegalArgumentException var6) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.PARSE.name(), "configBean.localDatetimeFormat", SQLParserErrors.SQL_PARSER_10, new Object[]{this.configBean.localDatetimeFormat, ErrorInformationRetriever.retrieveErrorCause(var6)}));
      }

      try {
         (new DateTimeFormatterBuilder()).parseLenient().appendPattern(this.configBean.zonedDatetimeFormat);
      } catch (IllegalArgumentException var5) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.PARSE.name(), "configBean.zonedDatetimeFormat", SQLParserErrors.SQL_PARSER_11, new Object[]{this.configBean.zonedDatetimeFormat, ErrorInformationRetriever.retrieveErrorCause(var5)}));
      }

      if (issues.isEmpty()) {
         this.dateTimeColumnHandler = new DateTimeColumnHandler(ZoneId.of(this.configBean.dbTimeZone), false, this.configBean.dateFormat, this.configBean.localDatetimeFormat, this.configBean.zonedDatetimeFormat);
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      Iterator recordIterator = batch.getRecords();
      List parseFutures = new LinkedList();
      int sequence = 0;
      parseFutures.clear();

      Record record;
      while(recordIterator.hasNext()) {
         record = (Record)recordIterator.next();

         try {
            String sql = record.has(this.configBean.sqlField) ? record.get(this.configBean.sqlField).getValueAsString() : null;
            if (StringUtils.isEmpty(sql)) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, SQLParserErrors.SQL_PARSER_00, new Object[]{record, this.configBean.sqlField}));
            } else {
               Record finalRecord = record;
               Future var10003 = this.parsingExecutor.submit(() -> {
                  return this.parseRecord(finalRecord, sql);
               });
               ++sequence;
               parseFutures.add(new FutureWrapper(var10003, sql, sequence));
            }
         } catch (Exception var18) {
            Throwable cause = var18.getCause();
            String exceptionInformation = var18.getMessage() + (cause != null ? " - " + cause.getMessage() : "");
            LOG.error(ErrorLogFormatter.formatException(SQLParserErrors.SQL_PARSER_03, var18, new Object[]{exceptionInformation}));
            throw new StageException(SQLParserErrors.SQL_PARSER_03, new Object[]{exceptionInformation, var18});
         }
      }

      int parsedRecs = 0;
      Iterator var21 = parseFutures.iterator();

      while(var21.hasNext()) {
         FutureWrapper recordFuture = (FutureWrapper)var21.next();

         try {
            boolean done = false;
            record = null;

            while(!done) {
               try {
                  record = (Record)recordFuture.getFuture().get(1000L, TimeUnit.MILLISECONDS);
                  done = true;
               } catch (TimeoutException var17) {
                  try {
                     Thread.sleep(50L);
                  } catch (InterruptedException var16) {
                     done = true;
                     Thread.currentThread().interrupt();
                  }
               }
            }

            if (record != null) {
               singleLaneBatchMaker.addRecord(record);
               ++parsedRecs;
            } else {
               LOG.warn("Obtained an empty record while parsing <{}>", recordFuture.getSql());
            }
         } catch (ExecutionException | InterruptedException var19) {
            Exception exception = var19;
            StageException managedException = this.getStageException(var19);
            if (managedException != null) {
               throw managedException;
            }

            String errorSql = recordFuture != null ? (recordFuture.getSql() != null ? recordFuture.getSql() : "Empty") : "Unknown";
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_405, var19, new Object[]{errorSql}));

            try {
               this.errorRecordHandler.onError(JdbcErrors.JDBC_405, new Object[]{exception});
            } catch (StageException var14) {
               LOG.debug("Stage Exception!: {}", var14.getMessage());
               throw var14;
            } catch (NullPointerException var15) {
               LOG.debug("Null Pointer Exception!: {}", var15.getMessage());
               throw new StageException(JdbcErrors.JDBC_405, new Object[]{var19, var15});
            }
         }
      }

      if (sequence != parsedRecs) {
         LOG.warn("Output from SQL Parser count doesn't match input to threads. {} != {}", parsedRecs, sequence);
      }

   }

   private Record parseRecord(Record record, String sql) throws StageException {
      Record returnRecord = null;
      int operationCode = this.getOp(sql);

      try {
         Map columns = new LinkedHashMap();
         Map whereValues = new LinkedHashMap();
         boolean emptySQL = false;
         String schema = null;
         String table = null;
         SchemaAndTable schemaAndTable = new SchemaAndTable(schema, table);
         Set columnsExpected = null;
         if (this.configBean.useNewParser) {
            try {
               TableMetadata tableMetadata = SQLParserUtils.process((SQLParser)this.sqlParser.get(), sql, operationCode, this.configBean.allowNulls, this.configBean.caseSensitive, columnsExpected);
               columns = tableMetadata.getColumns();
               whereValues = tableMetadata.getWhereValues();
               schema = tableMetadata.getSchema();
               table = tableMetadata.getTable();
               schemaAndTable = new SchemaAndTable(schema, table);
               if (this.configBean.resolveSchema && schemaAndTable.isNotEmpty()) {
                  if (!this.tableSchemas.containsKey(schemaAndTable)) {
                     this.resolveSchema(schemaAndTable);
                  }

                  if (this.configBean.allowNulls) {
                     columnsExpected = ((Map)this.tableSchemas.get(schemaAndTable)).keySet();
                     SQLParserUtils.putAbsentColumns((Map)columns, this.configBean.allowNulls, columnsExpected);
                  }
               }
            } catch (UnparseableEmptySQLException var16) {
               LOG.debug("Empty SQL: '{}'. That is probably caused by an unsupported column type.", var16.getMessage());
               emptySQL = true;
            }
         } else {
            this.sqlListener.reset();
            if (this.configBean.caseSensitive) {
               this.sqlListener.setCaseSensitive();
            }

            if (this.configBean.allowNulls) {
               this.sqlListener.allowNulls();
            }

            if (StringUtils.isBlank(sql)) {
               LOG.debug("Empty SQL: That is probably caused by a column type not supported.");
               emptySQL = true;
            } else {
               try {
                  this.parseTreeWalker.walk(this.sqlListener, ParseUtil.getParserRuleContext(sql, operationCode));
               } catch (IndexOutOfBoundsException var15) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, SQLParserErrors.SQL_PARSER_08, new Object[]{sql}));
               }

               columns = this.sqlListener.getColumns();
               whereValues = this.sqlListener.getWhereValues();
               schema = this.sqlListener.getSchema();
               table = this.sqlListener.getTable();
               schemaAndTable = new SchemaAndTable(schema, table);
               if (this.configBean.resolveSchema && schemaAndTable.isNotEmpty()) {
                  if (!this.tableSchemas.containsKey(schemaAndTable)) {
                     this.resolveSchema(schemaAndTable);
                  }

                  if (this.configBean.allowNulls) {
                     columnsExpected = ((Map)this.tableSchemas.get(schemaAndTable)).keySet();
                     SQLParserUtils.putAbsentColumns((Map)columns, this.configBean.allowNulls, columnsExpected);
                  }
               }
            }
         }

         if (StringUtils.isNotEmpty(table)) {
            record.getHeader().setAttribute("sql.table", table);
            if (record.getHeader().getAttribute("TABLE_NAME") == null) {
               record.getHeader().setAttribute("TABLE_NAME", table);
            }
         }

         if (StringUtils.isNotEmpty(schema) && record.getHeader().getAttribute("TABLE_SCHEMA") == null) {
            record.getHeader().setAttribute("TABLE_SCHEMA", schema);
         }

         if (this.configBean.putPseudocolumnsInHeader) {
            Map pseudocolumns = SQLParserUtils.filterPseudocolumns((Map)columns);
            Iterator var13 = pseudocolumns.entrySet().iterator();

            while(var13.hasNext()) {
               Map.Entry pseudocolumn = (Map.Entry)var13.next();
               record.getHeader().setAttribute("oracle.pseudocolumn." + (String)pseudocolumn.getKey(), (String)pseudocolumn.getValue());
               ((Map)columns).remove(pseudocolumn.getKey());
            }
         }

         Map fields = new HashMap();
         if (!this.configBean.resolveSchema) {
            record.set(this.configBean.resultFieldPath, this.createUnparsedField((Map)columns, fields));
            returnRecord = record;
         } else {
            if (!this.tableSchemas.containsKey(schemaAndTable)) {
               this.resolveSchema(schemaAndTable);
            }

            boolean isRetry = false;

            do {
               try {
                  record.getHeader().setAttribute("sdc.operation.type", String.valueOf(ParseUtil.getOperation(operationCode)));
                  if (this.addFields(schemaAndTable, (Map)columns, record, fields)) {
                     returnRecord = record;
                  }
               } catch (SchemaMismatchException var17) {
                  if (isRetry) {
                     this.errorRecordHandler.onError(new OnRecordErrorException(record, SQLParserErrors.SQL_PARSER_01, new Object[]{Joiner.on(",").join(var17.missingCols), table}));
                     isRetry = false;
                  } else {
                     this.resolveSchema(schemaAndTable);
                     isRetry = true;
                  }
               }
            } while(isRetry);
         }

         if (OracleCDCOperation.fromOpCode(operationCode) == OracleCDCOperation.UPDATE) {
            this.generatePrimaryKeyValues(schemaAndTable, fields, (Map)whereValues, record, returnRecord);
         }
      } catch (UnparseableSQLException var18) {
         String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var18);
         LOG.error(ErrorLogFormatter.formatException(SQLParserErrors.SQL_PARSER_02, var18, new Object[]{sql, errorInfo}));
         this.errorRecordHandler.onError(new OnRecordErrorException(record, SQLParserErrors.SQL_PARSER_02, new Object[]{sql, errorInfo}));
      } catch (SQLParseException var19) {
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_96, var19, new Object[]{sql, var19.origin, var19.reason}));
         throw new StageException(JdbcErrors.JDBC_96, new Object[]{sql, var19.origin, var19.reason});
      }

      return returnRecord;
   }

   private void generatePrimaryKeyValues(SchemaAndTable schemaAndTable, Map fields, Map whereValues, Record inputRecord, Record outputRecord) throws StageException {
      Map primaryKeyBefore = new HashMap();
      Map primaryKeyAfter = new HashMap();
      String primaryKeysJson;
      if (!this.configBean.resolveSchema) {
         primaryKeysJson = inputRecord.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get());
         if (primaryKeysJson == null) {
            if (!this.warnedSchemaAndTableList.contains(schemaAndTable)) {
               this.warnedSchemaAndTableList.add(schemaAndTable);
               LOG.warn(ErrorLogFormatter.formatError(SQLParserErrors.SQL_PARSER_05, new Object[]{inputRecord}));
            }
         } else if (!this.tablePrimaryKeysSpecificationJsonExtendedMap.containsKey(primaryKeysJson)) {
            try {
               Map<String, ColumnDescription> extendedPrimaryKeys = TableDescription.deserialize(primaryKeysJson);
               Map basicPrimaryKeys = new LinkedHashMap();
               extendedPrimaryKeys.forEach((column, description) -> {
                  basicPrimaryKeys.put(column, new ColumnDescription(description.getType(), true));
               });
               this.tablePrimaryKeysSpecificationJsonExtendedMap.put(primaryKeysJson, extendedPrimaryKeys);
               this.tablePrimaryKeysSpecificationJsonBasicMap.put(primaryKeysJson, basicPrimaryKeys);
            } catch (IOException var15) {
               String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var15);
               LOG.error(ErrorLogFormatter.formatException(SQLParserErrors.SQL_PARSER_06, var15, new Object[]{inputRecord, errorInfo}));
               throw new StageException(SQLParserErrors.SQL_PARSER_06, new Object[]{inputRecord, errorInfo});
            }
         }
      }

      primaryKeysJson = inputRecord.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get());
      Map specificationInUse = this.configBean.resolveSchema ? (this.tableSchemas.containsKey(schemaAndTable) ? (Map)this.tableSchemas.get(schemaAndTable) : new HashMap()) : (StringUtils.isBlank(primaryKeysJson) ? new HashMap() : (Map)this.tablePrimaryKeysSpecificationJsonBasicMap.get(primaryKeysJson));
      Iterator var18 = ((Map)specificationInUse).entrySet().iterator();

      while(var18.hasNext()) {
         Map.Entry dictionaryColumn = (Map.Entry)var18.next();
         if (((ColumnDescription)dictionaryColumn.getValue()).isPrimaryKey()) {
            if (fields.containsKey(dictionaryColumn.getKey())) {
               primaryKeyAfter.put((String)dictionaryColumn.getKey(), (Field)fields.get(dictionaryColumn.getKey()));
               primaryKeyBefore.put((String)dictionaryColumn.getKey(), (Field)fields.get(dictionaryColumn.getKey()));
            } else {
               LOG.warn(String.format("No Field produced for primary key column: schema - %s / table - %s / column - %s", schemaAndTable.getSchema(), schemaAndTable.getTable(), dictionaryColumn.getKey()));
            }

            if (whereValues.containsKey(dictionaryColumn.getKey())) {
               String whereColumnName = (String)dictionaryColumn.getKey();
               String whereColumnValue = (String)whereValues.get(whereColumnName);
               Field field = ParseUtil.generateField(whereColumnName, whereColumnValue, ((ColumnDescription)dictionaryColumn.getValue()).getType(), this.dateTimeColumnHandler);
               if (field != null) {
                  primaryKeyBefore.put((String)dictionaryColumn.getKey(), field);
                  if (!primaryKeyAfter.containsKey(dictionaryColumn.getKey())) {
                     primaryKeyAfter.put((String)dictionaryColumn.getKey(), field);
                  }
               } else {
                  LOG.warn(String.format("No Field for old primary key produced for primary key column: schema - %s / table - %s / column - %s", schemaAndTable.getSchema(), schemaAndTable.getTable(), dictionaryColumn.getKey()));
               }
            }

            if (primaryKeyBefore.containsKey(dictionaryColumn.getKey())) {
               outputRecord.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get((String)dictionaryColumn.getKey()), ((Field)primaryKeyBefore.get(dictionaryColumn.getKey())).getValueAsString());
            }

            if (primaryKeyAfter.containsKey(dictionaryColumn.getKey())) {
               outputRecord.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get((String)dictionaryColumn.getKey()), ((Field)primaryKeyAfter.get(dictionaryColumn.getKey())).getValueAsString());
            }
         }
      }

   }

   private boolean handleUnsupportedFieldTypes(Record r, String error) {
      switch (this.configBean.unsupportedFieldOp) {
         case SEND_TO_PIPELINE:
            LOG.warn(Utils.format(UNSUPPORTED_SEND_TO_PIPELINE, new Object[]{error, r.getHeader().getAttribute("sql.table")}));
            return true;
         case TO_ERROR:
            LOG.warn(Utils.format(UNSUPPORTED_TO_ERR, new Object[]{error, r.getHeader().getAttribute("sql.table")}));
            ((Processor.Context)this.getContext()).toError(r, JdbcErrors.JDBC_85, new Object[]{error, r.getHeader().getAttribute("sql.table")});
            return false;
         case DISCARD:
            LOG.warn(Utils.format(UNSUPPORTED_DISCARD, new Object[]{error, r.getHeader().getAttribute("sql.table")}));
            return false;
         default:
            throw new IllegalStateException("Unknown Record Handling option");
      }
   }

   private boolean addFields(SchemaAndTable table, Map columns, Record record, Map mappedFields) throws SchemaMismatchException, StageException {
      Map fields = new LinkedHashMap();
      List mismatched = new ArrayList();
      List<UnsupportedFieldTypeException> unsupportedFieldTypeExceptions = new LinkedList();
      Iterator var8 = columns.entrySet().iterator();

      while(var8.hasNext()) {
         Map.Entry col = (Map.Entry)var8.next();
         String columnName = (String)col.getKey();
         ColumnDescription columnDescription = (ColumnDescription)((Map)this.tableSchemas.get(table)).get(columnName);
         Integer type = columnDescription == null ? null : columnDescription.getType();
         if (type == null) {
            Pseudocolumn pseudocolumn = Pseudocolumn.obtainPseudoclumnByName(columnName);
            if (pseudocolumn != null) {
               fields.put(columnName, Field.create((String)col.getValue()));
               mappedFields.put(columnName, (Field)fields.get(columnName));
            } else {
               mismatched.add(columnName);
            }
         } else {
            try {
               Field field = ParseUtil.generateField(columnName, (String)col.getValue(), type, this.dateTimeColumnHandler);
               fields.put(columnName, field);
               mappedFields.put(columnName, (Field)fields.get(columnName));
               if (this.decimalColumns.containsKey(table) && ((Map)this.decimalColumns.get(table)).containsKey(columnName)) {
                  String precision = String.valueOf(((PrecisionAndScale)((Map)this.decimalColumns.get(table)).get(columnName)).precision);
                  String scale = String.valueOf(((PrecisionAndScale)((Map)this.decimalColumns.get(table)).get(columnName)).scale);
                  record.getHeader().setAttribute(CommonDatabaseHeader.COLUMN_PRECISION.get(columnName), precision);
                  record.getHeader().setAttribute(CommonDatabaseHeader.COLUMN_SCALE.get(columnName), scale);
                  field.setAttribute("precision", precision);
                  field.setAttribute("scale", scale);
               }
            } catch (UnsupportedFieldTypeException var16) {
               unsupportedFieldTypeExceptions.add(var16);
            }
         }
      }

      if (!mismatched.isEmpty()) {
         throw new SchemaMismatchException(table, mismatched);
      } else {
         if (this.configBean.sendUnsupportedFields) {
            unsupportedFieldTypeExceptions.forEach((ex) -> {
               fields.put(ex.column, Field.create(ex.columnVal));
               mappedFields.put(ex.column, (Field)fields.get(ex.column));
            });
         }

         Map sortedFields = this.sortFields(fields, table);
         record.set(this.configBean.resultFieldPath, Field.create(sortedFields));
         if (!unsupportedFieldTypeExceptions.isEmpty()) {
            List errorColumns = (List)unsupportedFieldTypeExceptions.stream().map((ex) -> {
               String fieldTypeName = (String)ParseUtil.JDBCTypeNames.getOrDefault(ex.fieldType, "unknown");
               return "[Column = '" + ex.column + "', Type = '" + fieldTypeName + "', Value = '" + ex.columnVal + "']";
            }).collect(Collectors.toList());
            return this.handleUnsupportedFieldTypes(record, Joiner.on(",").join(errorColumns));
         } else {
            return true;
         }
      }
   }

   private Map sortFields(Map fields, SchemaAndTable table) {
      Object sortedFields;
      if (table != null) {
         sortedFields = new LinkedHashMap();
         Iterator var4 = ((Map)this.tableSchemas.get(table)).keySet().iterator();

         while(var4.hasNext()) {
            String column = (String)var4.next();
            if (fields.containsKey(column)) {
               ((Map)sortedFields).put(column, (Field)fields.get(column));
               fields.remove(column);
            }
         }

         ((Map)sortedFields).putAll(fields);
      } else {
         sortedFields = fields;
      }

      return (Map)sortedFields;
   }

   private void resolveSchema(SchemaAndTable schemaAndTable) throws StageException {
      Map columns = new LinkedHashMap();
      Map primaryKeyColumns = new LinkedHashMap();
      String query = Utils.format("select * from {}{} where 1 = 0", new Object[]{StringUtils.isNotEmpty(schemaAndTable.getSchema()) ? "\"" + schemaAndTable.getSchema() + "\"." : "", "\"" + schemaAndTable.getTable() + "\""});

      try {
         Statement statement = this.connection.createStatement();

         try {
            ResultSet resultSet = statement.executeQuery(query);

            try {
               ResultSetMetaData md = resultSet.getMetaData();
               int colCount = md.getColumnCount();

               for(int i = 1; i <= colCount; ++i) {
                  int colType = md.getColumnType(i);
                  String colName = md.getColumnName(i);
                  if (!this.configBean.caseSensitive) {
                     colName = colName.toUpperCase();
                  }

                  if (colType == 91 || colType == 92 || colType == 93) {
                     ((Map)this.dateTimeColumns.computeIfAbsent(schemaAndTable, (k) -> {
                        return new LinkedHashMap();
                     })).put(colName, md.getColumnTypeName(i));
                  }

                  if (colType == 3 || colType == 2) {
                     ((Map)this.decimalColumns.computeIfAbsent(schemaAndTable, (k) -> {
                        return new LinkedHashMap();
                     })).put(colName, new PrecisionAndScale(md.getPrecision(i), md.getScale(i)));
                  }

                  columns.put(colName, new ColumnDescription(md.getColumnType(i)));
                  primaryKeyColumns.put(colName, new ExtendedColumnDescription(md.getColumnType(i), md.getColumnDisplaySize(i), md.getPrecision(i), md.getScale(i), md.isSigned(i), md.isCurrency(i)));
               }

               this.annotatePrimaryKeys(schemaAndTable.getSchema(), schemaAndTable.getTable(), columns, primaryKeyColumns);
               this.tableSchemas.put(schemaAndTable, columns);
               this.tablePrimaryKeysSpecification.put(schemaAndTable, (new TableDescription(columns, primaryKeyColumns)).serialize());
            } catch (Throwable var14) {
               if (resultSet != null) {
                  try {
                     resultSet.close();
                  } catch (Throwable var13) {
                     var14.addSuppressed(var13);
                  }
               }

               throw var14;
            }

            if (resultSet != null) {
               resultSet.close();
            }
         } catch (Throwable var15) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var12) {
                  var15.addSuppressed(var12);
               }
            }

            throw var15;
         }

         if (statement != null) {
            statement.close();
         }

      } catch (SQLException var16) {
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var16);
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var16);
         if (!errorCode.equals(GenericSQLErrorCodeRetriever.getInstance().getDefaultErrorCode()) && !errorCode.equals(GenericSQLErrorCodeRetriever.getInstance().getDefaultConnectionErrorCode())) {
            LOG.error(ErrorLogFormatter.formatException(errorCode, var16, new Object[]{errorInformation}));
            throw new StageException(errorCode, new Object[]{errorInformation, var16});
         } else {
            LOG.error(ErrorLogFormatter.formatException(SQLParserErrors.SQL_PARSER_04, var16, new Object[]{schemaAndTable, errorInformation}));
            throw new StageException(SQLParserErrors.SQL_PARSER_04, new Object[]{schemaAndTable, errorInformation, var16});
         }
      } catch (IOException var17) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var17);
         LOG.error(ErrorLogFormatter.formatException(SQLParserErrors.SQL_PARSER_04, var17, new Object[]{schemaAndTable, errorInformation}));
         throw new StageException(SQLParserErrors.SQL_PARSER_04, new Object[]{schemaAndTable, var17});
      }
   }

   private void annotatePrimaryKeys(String schema, String table, Map columns, Map<String, Object> primaryKeyColumns) {
      List<String> primaryKeys = this.jdbcUtil.getPrimaryKeys(this.connection, schema, table);
      if (!this.configBean.caseSensitive) {
         primaryKeys.replaceAll(String::toUpperCase);
         primaryKeyColumns.entrySet().removeIf((e) -> {
            return !primaryKeys.contains(e.getKey());
         });
      }

      Iterator var6 = primaryKeys.iterator();

      while(var6.hasNext()) {
         String primaryKey = (String)var6.next();
         if (!columns.containsKey(primaryKey)) {
            throw new StageException(JdbcErrors.JDBC_625, new Object[]{schema, table, primaryKey});
         }

         ((ColumnDescription)columns.get(primaryKey)).setPrimaryKey(true);
      }

   }

   private Field createUnparsedField(Map<String, String> unparsed, Map mappedFields) {
      Map fields = new LinkedHashMap();
      unparsed.forEach((k, v) -> {
         fields.put(k, Field.create(v));
      });
      fields.forEach((column, field) -> {
         mappedFields.put(column, field);
      });
      return Field.create(fields);
   }

   private int getOp(String sql) {
      String operationStr = sql.split("\\s+")[0];
      if ("INSERT".equalsIgnoreCase(operationStr)) {
         return OracleCDCOperation.INSERT.getCode();
      } else if ("UPDATE".equalsIgnoreCase(operationStr)) {
         return OracleCDCOperation.UPDATE.getCode();
      } else if ("DELETE".equalsIgnoreCase(operationStr)) {
         return OracleCDCOperation.DELETE.getCode();
      } else {
         throw new UnsupportedOperationException(Utils.format("Unsupported Operation: '{}'", new Object[]{operationStr}));
      }
   }

   private StageException getStageException(Throwable throwable) {
      StageException exception = null;
      if (throwable instanceof StageException) {
         exception = (StageException)throwable;
      } else if (throwable.getCause() != null && throwable.getCause() instanceof StageException) {
         exception = (StageException)throwable.getCause();
      }

      return exception;
   }

   public void destroy() {
      try {
         if (this.parsingExecutor != null) {
            this.parsingExecutor.shutdownNow();
         }

         if (this.connection != null) {
            this.connection.close();
         }

         if (this.dataSource != null) {
            this.dataSource.close();
         }
      } catch (SQLException var2) {
         LOG.warn("Error while closing connection to database", var2);
      } catch (Exception var3) {
         LOG.warn("Error releasing resources", var3);
      }

   }

   static {
      UNSUPPORTED_TO_ERR = JdbcErrors.JDBC_85.getMessage() + ". Sending to error as configured";
      UNSUPPORTED_DISCARD = JdbcErrors.JDBC_85.getMessage() + ". Discarding record as configured";
      UNSUPPORTED_SEND_TO_PIPELINE = JdbcErrors.JDBC_85.getMessage() + ". Sending to pipeline as configured";
   }

   private class SchemaMismatchException extends Exception {
      final SchemaAndTable table;
      final List missingCols;

      public SchemaMismatchException(SchemaAndTable table, List missingCols) {
         this.table = table;
         this.missingCols = missingCols;
      }
   }
}
