package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Strings;
import com.google.common.base.Throwables;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueList;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueString;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.OracleErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.lib.jdbc.OracleErrors;
import com.streamsets.pipeline.lib.jdbc.PrecisionAndScale;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContextUtil;
import com.streamsets.pipeline.lib.jdbc.parser.sql.DateTimeColumnHandler;
import com.streamsets.pipeline.lib.jdbc.parser.sql.LobOperation;
import com.streamsets.pipeline.lib.jdbc.parser.sql.LobType;
import com.streamsets.pipeline.lib.jdbc.parser.sql.MetaHeader;
import com.streamsets.pipeline.lib.jdbc.parser.sql.ParseUtil;
import com.streamsets.pipeline.lib.jdbc.parser.sql.ParseUtilParameters;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLListener;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLParser;
import com.streamsets.pipeline.lib.jdbc.parser.sql.SQLParserUtils;
import com.streamsets.pipeline.lib.jdbc.parser.sql.TableMetadata;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnparseableEmptySQLException;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnparseableSQLException;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeException;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.offset.OffsetManager;
import com.streamsets.pipeline.lib.operation.OperationType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.exception.NoReceiverErrorHandler;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.ChangeTypeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.SchemaAndTable;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.SchemaTableConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.ColumnDescription;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.ExtendedColumnDescription;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LogMinerQueue;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.OracleCDCHelper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.OracleCDCWindow;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.HaltBaseline;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCSourceMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCSourceMiningState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleErrorMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.ConnectionBodyguard;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.DayLightSavingTimeAnalysis;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.ErrorAndCause;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.LastCommitOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.LocalDateTimeWindow;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.OperationStamp;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.RecordErrorString;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.RecordOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.RecordTxnInfo;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.TableDescription;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.TableFilter;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.TransactionIdKey;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future.FutureAggregator;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future.FutureItem;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future.FutureWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future.ParsingTimeoutException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error.OracleCDCRecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error.OracleCDCUnrecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error.UnexpectedException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.offset.OracleCDCOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.offset.OracleCDCOffsetVersion2;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.DayLightSavingTimeAssistant;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.LogMinerWorkerState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.OracleCDCSourceMetrics;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.OracleCDCSourceState;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLRecoverableException;
import java.sql.Statement;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.jcip.annotations.GuardedBy;
import org.antlr.v4.runtime.tree.ParseTreeListener;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.jdbi.v3.core.Jdbi;
import org.jetbrains.annotations.NotNull;
import org.parboiled.Parboiled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OracleCDCSource extends BaseSource {
   private final UUID uuid;
   private final DateTimeFormatter traceDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
   private static final Logger LOG = LoggerFactory.getLogger(OracleCDCSource.class);
   private static final String HIKARI_CONNECTION_CONFIG_PREFIX = "hikariConfigBean.connection.";
   public static final String DRIVER_CLASSNAME = "hikariConfigBean.driverClassName";
   private static final String USERNAME = "hikariConfigBean.connection.username";
   private static final String CONNECTION_STR = "hikariConfigBean.connection.connectionString";
   private static final String CHANGE_TYPES = "oracleCDCConfigBean.baseConfigBean.changeTypes";
   private static final String SCHEMA_TABLE_CONFIGS = "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs";
   private static final String SCHEMA_PARAM = "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs.schema";
   private static final String TABLE_PATTERNS_PARAM = "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs.schema";
   private static final String EXCLUSION_PATTERNS_PARAM = "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs.schema";
   private static final String START_SCN_CONFIG = "oracleCDCConfigBean.startSCN";
   private static final String START_DATE_CONFIG = "oracleCDCConfigBean.startDate";
   private static final String START_VALUE_CONFIG = "oracleCDCConfigBean.startValue";
   private static final String LOBS_ENABLED_CONFIG = "oracleCDCConfigBean.lobsEnabled";
   private static final String BUFFER_SIZE_CONFIG = "oracleCDCConfigBean.recordsCacheSize";
   private static final String BUFFER_DIRECTORY_CONFIG = "oracleCDCConfigBean.bufferDirectory";
   private static final String BUFFER_LOCATION_CONFIG = "oracleCDCConfigBean.bufferLocation";
   private static final String MAX_TRANSACTION_LENGTH_CONFIG = "oracleCDCConfigBean.txnWindow";
   private static final String LOGMINER_WINDOW_CONFIG = "oracleCDCConfigBean.logminerWindow";
   private static final String CURRENT_SCN = "SELECT CURRENT_SCN FROM GV$DATABASE";
   private static final String GET_OLDEST_SCN = "SELECT FIRST_CHANGE#, STATUS from GV$ARCHIVED_LOG WHERE STATUS = 'A' AND FIRST_CHANGE# > ? ORDER BY FIRST_CHANGE#";
   private static final String PREFIX = "oracle.cdc.";
   private static final String SSN = "oracle.cdc.SSN";
   private static final String RS_ID = "oracle.cdc.RS_ID";
   private static final String SCN = "oracle.cdc.scn";
   private static final String USER = "oracle.cdc.user";
   private static final String DDL_TEXT = "oracle.cdc.ddl";
   private static final String TIMESTAMP_HEADER = "oracle.cdc.timestamp";
   private static final String TABLE = "oracle.cdc.table";
   private static final String ROWID_KEY = "oracle.cdc.rowId";
   private static final String REDO_VALUE = "oracle.cdc.redoValue";
   private static final String UNDO_VALUE = "oracle.cdc.undoValue";
   private static final String PRECISION_TIMESTAMP = "oracle.cdc.precisionTimestamp";
   private static final String ORACLE_SEQUENCE = "oracle.cdc.sequence.oracle";
   private static final String INTERNAL_SEQUENCE = "oracle.cdc.sequence.internal";
   private static final String ORACLE_PSEUDOCOLUMNS = "oracle.cdc.oracle.pseudocolumn.";
   public static final String INTERNAL_PREFIX = "internal.";
   public static final String LOB_COLUMNS = "internal.lobColumns";
   private static final char LOB_COLUMN_SEPARATOR = ',';
   private static final String OPERATION_PREFIX = "oracle.cdc.operation.";
   public static final String LOB_LENGTH = "oracle.cdc.operation.lobLength";
   public static final String LOB_OFFSET = "oracle.cdc.operation.lobOffset";
   public static final String LOB_COLUMN_NAME = "oracle.cdc.operation.lobColumnName";
   public static final String LOB_OPERATION_NAME = "oracle.cdc.operation.lobOperationName";
   private static final String QUERY_KEY = "oracle.cdc.query";
   private static final String SCHEMA = "schema";
   private static final int MAX_RECORD_GENERATION_ATTEMPTS = 8;
   private static final int GET_TIME_FOR_SCN_MAX_ATTEMPTS = 30;
   private static final String XID = "oracle.cdc.xid";
   private static final String SEQ = "SEQ";
   private static final HashQueue EMPTY_LINKED_HASHSET = new InMemoryHashQueue(0);
   private static final String SENDING_TO_ERROR_AS_CONFIGURED = ". Sending to error as configured";
   private static final String UNSUPPORTED_TO_ERR;
   private static final String DISCARDING_RECORD_AS_CONFIGURED = ". Discarding record as configured";
   private static final String UNSUPPORTED_DISCARD;
   private static final String UNSUPPORTED_SEND_TO_PIPELINE;
   private static final String GENERATED_RECORD = "Generated Record: '{}' in transaction Id {}";
   private static final String FOUND_RECORDS_IN_TRANSACTION = "Found {} records in transaction ID {}";
   private static final String CURRENT_LATEST_SCN_IS = "Current latest SCN is: {}";
   private static final String ROLLBACK_MESSAGE = "got rollback for {} - transaction discarded.";
   private static final String ROLLBACK_STRING = "rollback";
   private static final String SKIP = "skip";
   private static final String ONE = "1";
   private static final int SLEEP_PHASE_DURATION = 30000;
   private DateTimeColumnHandler dateTimeColumnHandler;
   private boolean sentInitialSchemaEvent = false;
   private File txnBufferLocation;
   private final Lock bufferedRecordsLock = new ReentrantLock();
   private final BlockingQueue asynchronousExceptions = new LinkedBlockingQueue(1);
   @GuardedBy("bufferedRecordsLock")
   private final BufferedTransactionsManager bufferedTransactions = new BufferedTransactionsManager();
   private BlockingQueue<RecordOffset> recordQueue;
   private final BlockingQueue<RecordErrorString> errorRecords = new LinkedBlockingQueue<>();
   private final BlockingQueue<String> unparseable = new LinkedBlockingQueue<>();
   private final BlockingQueue<RecordTxnInfo> expiredRecords = new LinkedBlockingQueue<>();
   private final BlockingQueue<ErrorAndCause> otherErrors = new LinkedBlockingQueue<>();
   private String offsetMode;
   private ZoneId zoneId;
   private Record dummyRecord;
   private boolean useLocalBuffering;
   private boolean continuousMine;
   private OracleCDCSourceState stageState;
   private OracleCDCSourceMetrics stageMetrics;
   private final LogMinerWorkerState logMinerWorkerState = new LogMinerWorkerState();
   private final ExecutorService generationExecutor;
   private Future generationTask;
   private static final String CONFIG_PROPERTY = "com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.addrecordstoqueue";
   private static final boolean CONFIG_PROPERTY_DEFAULT_VALUE = false;
   private boolean useNewAddRecordsToQueue;
   private long errorsInSink;
   private boolean checkBatchSize = true;
   private static final String GET_SYSTIMESTAMP;
   private final Pattern ddlPattern = Pattern.compile("(CREATE|ALTER|DROP|TRUNCATE).*", 2);
   public static final char LIKE_ESCAPE_CHARACTER = '/';
   public static final String LIKE_ESCAPE_STRING;
   public static final Pattern forbiddenSlashPattern;
   public static final Pattern unescapedOracleWildcard;
   private static final String TABLE_METADATA_TABLE_SCHEMA_CONSTANT = "TABLE_SCHEM";
   private static final String TABLE_METADATA_TABLE_NAME_CONSTANT = "TABLE_NAME";
   private static final String ORACLE_CDC_CLIENT_LOG_MINER_19_SHORT_PATTERN = "Action: %s - Message: %s";
   private final OracleCDCConfigBean configBean;
   private final HikariPoolConfigBean hikariConfigBean;
   private final List<TableFilter> tableFilters = new ArrayList<>();
   private final Map tableSchemas = new HashMap();
   private final Map tablePrimaryKeysSpecification = new HashMap();
   private final Map dateTimeColumns = new HashMap();
   private final Map decimalColumns = new HashMap();
   private final Map tableSchemaLastUpdate = new HashMap();
   private boolean shouldTrackDDL;
   private int databaseVersion;
   private LogMinerSession logMinerSession;
   private ErrorRecordHandler errorRecordHandler;
   private boolean containerized = false;
   private ConnectionBodyguard dmlConnectionBodyguard;
   private ConnectionBodyguard ddlConnectionBodyguard;
   private final ThreadLocal parseTreeWalker = ThreadLocal.withInitial(ParseTreeWalker::new);
   private final ThreadLocal sqlListener = ThreadLocal.withInitial(SQLListener::new);
   private final ThreadLocal sqlParser = ThreadLocal.withInitial(() -> {
      return (SQLParser)Parboiled.createParser(SQLParser.class, new Object[0]);
   });
   private ExecutorService parsingExecutor;
   private final JdbcUtil jdbcUtil;
   private final AtomicInteger internalSequence = new AtomicInteger(0);
   private OffsetManager offsetManager;
   private OperationStamp recoveryOffset = null;
   private OperationStamp initialOffset = null;
   private final OracleCDCConstants.RetryPolicy producePolicy;
   private int totalRecoveries;
   private boolean offset_scn_reached;

   public OracleCDCSource(HikariPoolConfigBean hikariConfigBean, OracleCDCConfigBean oracleCDCConfigBean) {
      this.producePolicy = OracleCDCConstants.RetryPolicy.PRODUCE;
      this.totalRecoveries = 0;
      this.offset_scn_reached = false;
      this.uuid = UUID.randomUUID();
      LOG.debug("Creating Oracle CDC Stage identified by {}", this.getUuid());
      Thread.currentThread().setName(String.format("%s - < %s >", Thread.currentThread().getName(), this.uuid));
      this.configBean = oracleCDCConfigBean;
      this.hikariConfigBean = hikariConfigBean;
      this.dmlConnectionBodyguard = new ConnectionBodyguard(hikariConfigBean, oracleCDCConfigBean);
      this.ddlConnectionBodyguard = new ConnectionBodyguard(hikariConfigBean, oracleCDCConfigBean);
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
      StringBuffer nameFormat = (new StringBuffer()).append("Oracle CDC Data Generator").append(" - ").append(" < %d > ").append(" - ").append(" < ").append(this.getUuid()).append(" >");
      this.generationExecutor = Executors.newSingleThreadExecutor((new ThreadFactoryBuilder()).setNameFormat(nameFormat.toString()).build());
   }

   public List init() {
      List issues = super.init();
      this.shouldTrackDDL = this.configBean.dictionary == DictionaryValues.DICT_FROM_REDO_LOGS;
      if (this.configBean.baseConfigBean.schemaTableConfigs.isEmpty()) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs", OracleErrors.ORACLE_CDC_CLIENT_INIT_24, new Object[0]));
      }

      if (!this.configBean.baseConfigBean.caseSensitive) {
         Iterator var3 = this.configBean.baseConfigBean.schemaTableConfigs.iterator();

         while(var3.hasNext()) {
            SchemaTableConfigBean tables = (SchemaTableConfigBean)var3.next();
            tables.schema = tables.schema.toUpperCase();
            tables.table = tables.table.toUpperCase();
            if (tables.excludePattern != null) {
               tables.excludePattern = tables.excludePattern.toUpperCase();
            }
         }
      }

      this.useNewAddRecordsToQueue = ((Source.Context)this.getContext()).getConfiguration().get("com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.addrecordstoqueue", false);
      LOG.info("Using configuration parameter in init(): {} = {} ", "com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.addrecordstoqueue", this.useNewAddRecordsToQueue);
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      this.useLocalBuffering = !((Source.Context)this.getContext()).isPreview() && this.configBean.bufferLocally;

      String relativePath;
      try {
         this.dmlConnectionBodyguard.initialize();
      } catch (OracleCDCUnrecoverableException var29) {
         relativePath = ErrorInformationRetriever.retrieveErrorCause(var29);
         if (var29.getCause() instanceof StageException) {
            StageException cause = (StageException)var29.getCause();
            LOG.error(ErrorLogFormatter.formatException(cause.getErrorCode(), cause, cause.getParams()));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.LEGACY.name(), "hikariConfigBean.driverClassName", cause.getErrorCode(), cause.getParams()));
         } else {
            LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_03, var29, new Object[]{this.hikariConfigBean.driverClassName, relativePath}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.LEGACY.name(), "hikariConfigBean.driverClassName", JdbcInitErrors.JDBC_INIT_03, new Object[]{this.hikariConfigBean.driverClassName, relativePath}));
         }
      }

      issues.addAll(this.hikariConfigBean.validateConfigs(this.getContext()));

      Object errorCode;
      String scnValue;
      try {
         this.dmlConnectionBodyguard.createSessionConnection();
      } catch (OracleCDCRecoverableException var28) {
         if (var28.getCause() instanceof StageException) {
            StageException cause = (StageException)var28.getCause();
            LOG.error(ErrorLogFormatter.formatException(cause.getErrorCode(), cause, cause.getParams()));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", cause.getErrorCode(), cause.getParams()));
         } else {
            Throwable cause = var28.getCause();
            scnValue = ErrorInformationRetriever.retrieveErrorCause(var28);
            errorCode = cause instanceof SQLException ? OracleErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause) : JdbcErrors.JDBC_00;
            LOG.error(ErrorLogFormatter.formatException((ErrorCode)errorCode, (Exception)cause, new Object[]{scnValue}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", (ErrorCode)errorCode, new Object[]{scnValue}));
         }

         return issues;
      }

      try {
         this.ddlConnectionBodyguard.initialize();
      } catch (OracleCDCUnrecoverableException var26) {
         relativePath = ErrorInformationRetriever.retrieveErrorCause(var26);
         LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_03, var26, new Object[]{this.hikariConfigBean.driverClassName, relativePath}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.LEGACY.name(), "hikariConfigBean.driverClassName", JdbcInitErrors.JDBC_INIT_03, new Object[]{this.hikariConfigBean.driverClassName, relativePath}));
      }

      try {
         this.ddlConnectionBodyguard.createSessionConnection();
      } catch (OracleCDCRecoverableException var27) {
         relativePath = ErrorInformationRetriever.retrieveErrorCause(var27);
         if (var27.getCause() instanceof StageException) {
            StageException cause = (StageException)var27.getCause();
            LOG.error(ErrorLogFormatter.formatException(cause.getErrorCode(), cause, cause.getParams()));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", cause.getErrorCode(), cause.getParams()));
         } else {
            Throwable cause = var27.getCause();
            errorCode = cause instanceof SQLException ? OracleErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause) : JdbcErrors.JDBC_00;
            LOG.error(ErrorLogFormatter.formatException((ErrorCode)errorCode, (Exception)cause, new Object[]{relativePath}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", (ErrorCode)errorCode, new Object[]{relativePath}));
         }

         return issues;
      }

      if (this.configBean.parseQuery && this.configBean.baseConfigBean.changeTypes.contains(ChangeTypeValues.SELECT_FOR_UPDATE)) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.baseConfigBean.changeTypes", OracleErrors.ORACLE_CDC_CLIENT_INIT_05, new Object[0]));
         return issues;
      } else {
         if (this.configBean.recordsCacheSize == 0) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.recordsCacheSize", JdbcInitErrors.JDBC_INIT_59, new Object[0]));
         }

         int recordQueueSize;
         if (this.configBean.recordsCacheSize == 0) {
            recordQueueSize = 2 * this.configBean.baseConfigBean.maxBatchSize;
         } else if (this.configBean.recordsCacheSize <= 0) {
            recordQueueSize = -this.configBean.recordsCacheSize * this.configBean.baseConfigBean.maxBatchSize;
         } else {
            recordQueueSize = this.configBean.recordsCacheSize;
         }

         this.recordQueue = new LinkedBlockingQueue(recordQueueSize);
         this.databaseVersion = this.getDBVersion(issues);
         if (this.databaseVersion == -1) {
            return issues;
         } else if (!this.dmlConnectionBodyguard.getSearchStringEscape().equals(LIKE_ESCAPE_STRING)) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs", OracleErrors.ORACLE_CDC_CLIENT_INIT_06, new Object[]{this.dmlConnectionBodyguard.getSearchStringEscape()}));
            return issues;
         } else {
            this.continuousMine = this.databaseVersion < 19 && !this.configBean.disableContinuousMine;
            this.zoneId = ZoneId.of(this.configBean.dbTimeZone);
            this.setStageState(new OracleCDCSourceState(this.zoneId));
            this.setStageMetrics(new OracleCDCSourceMetrics(this.getContext(), this.getStageState()));

            try {
               this.createLogMinerSession();
            } catch (OracleCDCUnrecoverableException var24) {
               scnValue = ErrorInformationRetriever.retrieveErrorCause(var24);
               LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_00, var24, new Object[]{scnValue}));
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", OracleErrors.ORACLE_CDC_CLIENT_INIT_00, new Object[]{scnValue}));
            } catch (OracleCDCRecoverableException var25) {
               try {
                  this.recoverLogMinerSession();
               } catch (OracleCDCUnrecoverableException var23) {
                  String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var23);
                  LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_01, var23, new Object[]{errorInformation}));
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", OracleErrors.ORACLE_CDC_CLIENT_INIT_01, new Object[]{errorInformation}));
               }
            }

            if (!issues.isEmpty()) {
               return issues;
            } else {
               this.dateTimeColumnHandler = new DateTimeColumnHandler(this.zoneId, this.configBean.convertTimestampToString);

               try {
                  switch (this.configBean.startValue) {
                     case SCN:
                        BigDecimal scn = this.getEndingSCN();
                        if ((new BigDecimal(this.configBean.startSCN)).compareTo(scn) > 0) {
                           scnValue = scn.toPlainString();
                           LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_07, new Object[]{scnValue}));
                           issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.startSCN", OracleErrors.ORACLE_CDC_CLIENT_INIT_07, new Object[]{scnValue}));
                        }
                        break;
                     case LATEST:
                        this.configBean.startDate = this.nowAtDBTz().format(this.dateTimeColumnHandler.dateFormatter);
                     case DATE:
                        try {
                           LocalDateTime startDate = this.dateTimeColumnHandler.getDate(this.configBean.startDate);
                           LocalDateTime nowAtDBTz = this.nowAtDBTz();
                           if (startDate.isAfter(nowAtDBTz)) {
                              LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_03, new Object[]{startDate, nowAtDBTz}));
                              issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.startDate", OracleErrors.ORACLE_CDC_CLIENT_INIT_03, new Object[]{startDate, nowAtDBTz}));
                           }
                        } catch (DateTimeParseException var21) {
                           LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_04, var21, new Object[0]));
                           issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.startDate", OracleErrors.ORACLE_CDC_CLIENT_INIT_04, new Object[0]));
                        }
                        break;
                     default:
                        LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_02, new Object[]{this.configBean.startValue}));
                        issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.startValue", OracleErrors.ORACLE_CDC_CLIENT_INIT_02, new Object[]{this.configBean.startValue}));
                  }
               } catch (DateTimeException | OracleCDCUnrecoverableException var22) {
                  LOG.error("Error building the start mining point", var22);
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.startValue", OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_16, new Object[0]));
               }

               if (!issues.isEmpty()) {
                  return issues;
               } else {
                  this.initializeTableFilters(issues);
                  if (!issues.isEmpty()) {
                     return issues;
                  } else {
                     this.initializeTableSchemasCache(this.databaseVersion, issues);
                     if (!issues.isEmpty()) {
                        return issues;
                     } else {
                        if (!this.configBean.bufferLocally && this.configBean.lobsEnabled) {
                           LOG.error("BLOB/CLOB support requires local buffering.");
                           issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.lobsEnabled", OracleErrors.ORACLE_CDC_CLIENT_INIT_23, new Object[0]));
                        }

                        if (this.useLocalBuffering && this.configBean.bufferLocation == BufferingValues.ON_DISK) {
                           File bufferDirectory = new File(Strings.isNullOrEmpty(this.configBean.bufferDirectory) ? System.getProperty("java.io.tmpdir") : this.configBean.bufferDirectory);
                           if (!Strings.isNullOrEmpty(this.configBean.bufferDirectory)) {
                              if (!bufferDirectory.exists()) {
                                 LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_08, new Object[]{this.configBean.bufferDirectory}));
                                 issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.bufferDirectory", OracleErrors.ORACLE_CDC_CLIENT_INIT_08, new Object[]{this.configBean.bufferDirectory}));
                              } else if (!bufferDirectory.canRead()) {
                                 LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_09, new Object[]{this.configBean.bufferDirectory}));
                                 issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.bufferDirectory", OracleErrors.ORACLE_CDC_CLIENT_INIT_09, new Object[]{this.configBean.bufferDirectory}));
                              } else if (!bufferDirectory.canWrite()) {
                                 LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_10, new Object[]{this.configBean.bufferDirectory}));
                                 issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.bufferDirectory", OracleErrors.ORACLE_CDC_CLIENT_INIT_10, new Object[]{this.configBean.bufferDirectory}));
                              }
                           }

                           if (!issues.isEmpty()) {
                              return issues;
                           }

                           relativePath = ((Source.Context)this.getContext()).getSdcId() + "/" + ((Source.Context)this.getContext()).getPipelineId() + "/" + ((Source.Context)this.getContext()).getStageInfo().getInstanceName();
                           this.txnBufferLocation = new File(bufferDirectory, relativePath);

                           try {
                              if (this.txnBufferLocation.exists()) {
                                 FileUtils.deleteDirectory(this.txnBufferLocation);
                                 LOG.info("Deleted " + this.txnBufferLocation.toString());
                              }

                              Files.createDirectories(this.txnBufferLocation.toPath());
                              LOG.info("Created " + this.txnBufferLocation.toString());
                           } catch (IOException var20) {
                              LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_11, var20, new Object[]{var20.getCause()}));
                              issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.bufferLocation", OracleErrors.ORACLE_CDC_CLIENT_INIT_11, new Object[]{var20.getCause()}));
                           }
                        }

                        if (!issues.isEmpty()) {
                           return issues;
                        } else {
                           if (this.configBean.bufferLocally) {
                              if (this.configBean.parseQuery) {
                                 this.parsingExecutor = Executors.newFixedThreadPool(this.configBean.parseThreadPoolSize, (new ThreadFactoryBuilder()).setNameFormat("Oracle CDC Origin Parse Thread - %d").build());
                              } else {
                                 this.parsingExecutor = Executors.newSingleThreadExecutor((new ThreadFactoryBuilder()).setNameFormat("Oracle CDC Origin Parse Thread - %d").build());
                              }
                           }

                           if (this.configBean.txnWindow < 0L) {
                              LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_25, new Object[]{this.configBean.txnWindow}));
                              issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.txnWindow", OracleErrors.ORACLE_CDC_CLIENT_INIT_25, new Object[]{this.configBean.txnWindow}));
                           }

                           if (this.configBean.logminerWindow < 0L) {
                              LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_26, new Object[]{this.configBean.logminerWindow}));
                              issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.logminerWindow", OracleErrors.ORACLE_CDC_CLIENT_INIT_26, new Object[]{this.configBean.logminerWindow}));
                           }

                           if (this.configBean.txnWindow >= this.configBean.logminerWindow) {
                              LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_14, new Object[]{this.configBean.logminerWindow, this.configBean.txnWindow}));
                              issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.logminerWindow", OracleErrors.ORACLE_CDC_CLIENT_INIT_14, new Object[]{this.configBean.logminerWindow, this.configBean.txnWindow}));
                           }

                           this.offsetMode = this.useLocalBuffering ? "uncommitted" : "committed";

                           try {
                              this.bufferedRecordsLock.lock();
                              this.bufferedTransactions.setBufferLocation(this.configBean.bufferLocation);
                              this.bufferedTransactions.setTxnBufferLocation(this.txnBufferLocation);
                           } finally {
                              this.bufferedRecordsLock.unlock();
                           }

                           DayLightSavingTimeAssistant dayLightSavingTimeAgent = new DayLightSavingTimeAssistant(this.zoneId);
                           DayLightSavingTimeAnalysis dayLightSavingTimeAnalysis = dayLightSavingTimeAgent.checkCriticalZone();
                           this.getStageState().getZoneId().set(dayLightSavingTimeAgent.getZoneId());
                           this.getStageState().getTimeZone().set(dayLightSavingTimeAgent.getTimeZone());
                           this.getStageState().getRulesVersion().set(dayLightSavingTimeAgent.getRulesVersion());
                           this.getStageState().getHonorsDST().set(dayLightSavingTimeAnalysis.isCriticalZone());
                           this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
                           this.offsetManager = new OffsetManager(OracleCDCOffset.class, this.getClass(), this.mappingParameters());
                           return issues;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) {
      try {
         if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
            String offset = this.internalProduce(lastSourceOffset, maxBatchSize, batchMaker);
            this.totalRecoveries = 0;
            return offset;
         } else {
            LOG.info("Shutdown in progress. Ignoring producing more records...");
            return lastSourceOffset;
         }
      } catch (OracleCDCRecoverableException | OracleCDCUnrecoverableException var7) {
         ++this.totalRecoveries;
         if ((long)this.totalRecoveries > this.producePolicy.getBackoffRetries()) {
            LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_03, var7, new Object[]{var7.getCause()}));
            throw new StageException(OracleErrors.ORACLE_CDC_CLIENT_03, new Object[]{var7});
         } else {
            long sleepTime = this.producePolicy.time((long)this.totalRecoveries);
            LOG.info("Waiting {} milliseconds before retrying a failing produce... retry {} out of {}", new Object[]{sleepTime, this.totalRecoveries, this.producePolicy.getBackoffRetries()});
            this.sleepCurrentThread((int)sleepTime);
            if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
               LOG.info("Sending empty batch...");
               return lastSourceOffset == null ? "{NO_OFFSET}" : lastSourceOffset;
            } else {
               LOG.info("Shutdown in progress. Ignoring retrying producing more records...");
               return lastSourceOffset;
            }
         }
      } catch (StageException var8) {
         throw var8;
      } catch (Exception var9) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_02, var9, new Object[]{var9.getCause()}));
         throw new StageException(OracleErrors.ORACLE_CDC_CLIENT_02, new Object[]{var9});
      }
   }

   public String internalProduce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws Exception {
      if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
         if (this.getStageState().getWindowMiningState().get() != OracleCDCSourceMiningState.ACTIVE) {
            this.sleepCurrentThread((int)this.producePolicy.getBackoffSeed());
            return lastSourceOffset == null ? "{NO_OFFSET}" : lastSourceOffset;
         } else if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
            if (lastSourceOffset != null && lastSourceOffset.equals("{NO_OFFSET}")) {
               this.offsetManager.deserialize(null);
            } else {
               this.offsetManager.deserialize(lastSourceOffset);
            }

            if (LOG.isDebugEnabled()) {
               LOG.debug(String.format("Input offset (string): %s", this.offsetManager.getCurrentOffsetString()));
               LOG.debug(String.format("Input offset (entity): %s", this.offsetManager.getCurrentOffsetEntity() == null ? "<null>" : ((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).toString()));
            }

            if (this.recoveryOffset == null) {
               if (this.offsetManager.getCurrentOffsetEntity() == null) {
                  this.recoveryOffset = new OperationStamp();
                  this.initialOffset = new OperationStamp();
               } else {
                  this.recoveryOffset = ((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getOldestPending() == null ? new OperationStamp() : (new OperationStamp()).setInitialized(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getOldestPending().isInitialized()).setTransaction(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getOldestPending().getTransaction()).setScn(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getOldestPending().getScn()).setTimestamp(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getOldestPending().getTimestamp());
                  this.initialOffset = (new OperationStamp()).setTransaction(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getTxnId()).setScn(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getScn() == null ? null : new BigDecimal(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getScn())).setTimestamp(((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).getTimestamp());
                  LOG.debug("Setting oldest pending operation to " + (this.recoveryOffset == null ? "<null>" : this.recoveryOffset.toString()));
               }
            }

            if (this.dummyRecord == null) {
               this.dummyRecord = ((Source.Context)this.getContext()).createRecord("DUMMY");
            }

            int batchSize = Math.min(this.configBean.baseConfigBean.maxBatchSize, maxBatchSize);
            if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.configBean.baseConfigBean.maxBatchSize > maxBatchSize) {
               ((Source.Context)this.getContext()).reportError(JdbcInitErrors.JDBC_INIT_44, new Object[]{maxBatchSize});
               this.checkBatchSize = false;
            }

            int recordGenerationAttempts = 0;
            boolean recordsProduced = false;
            this.errorsInSink = 0L;
            this.pollForExceptions();
            int totalBatchCounter = 0;

            while(!((Source.Context)this.getContext()).isStopped() && !recordsProduced && recordGenerationAttempts++ < 8) {
               if (recordGenerationAttempts > 1) {
                  LOG.debug("No records produced yet. Iteration {} out of {}", recordGenerationAttempts, 8);
               }

               if (!this.sentInitialSchemaEvent) {
                  Iterator var8 = this.tableSchemas.keySet().iterator();

                  while(var8.hasNext()) {
                     SchemaAndTable schemaAndTable = (SchemaAndTable)var8.next();
                     ((Source.Context)this.getContext()).toEvent(this.createEventRecord(OracleCDCSource.DDL_EVENT.STARTUP, null, schemaAndTable, "0", true, null));
                  }

                  this.publishLineageEvent(this.tableSchemas.keySet());
                  this.sentInitialSchemaEvent = true;
               }

               try {
                  if (!this.getLogMinerWorkerState().isGenerationStarted()) {
                     this.startGeneratorThread();
                  }
               } catch (StageException var24) {
                  LOG.error("Severe error while attempting to produce records", var24);
                  throw new OracleCDCUnrecoverableException(var24);
               } catch (OracleCDCUnrecoverableException var25) {
                  OracleCDCUnrecoverableException oracleCDCUnrecoverableException = var25;
                  if (((Source.Context)this.getContext()).isPreview()) {
                     LOG.warn("Exception while previewing", var25);
                     ((OracleCDCOffset)this.offsetManager.init().getCurrentOffsetEntity()).invalidate();
                     return this.offsetManager.serialize();
                  }

                  LOG.error("Unexpected error while attempting to produce records", var25);

                  try {
                     LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_04, oracleCDCUnrecoverableException, new Object[]{oracleCDCUnrecoverableException.getCause()}));
                     throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_04, new Object[]{Utils.format(OracleErrors.ORACLE_CDC_CLIENT_04.getMessage(), new Object[]{oracleCDCUnrecoverableException.getMessage()}), oracleCDCUnrecoverableException}));
                  } catch (NullPointerException var21) {
                     LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_01, var21, new Object[]{var21.getCause()}));
                     throw new StageException(OracleErrors.ORACLE_CDC_CLIENT_01, new Object[]{Utils.format(OracleErrors.ORACLE_CDC_CLIENT_01.getMessage(), new Object[]{Throwables.getStackTraceAsString(var25)}), var21});
                  }
               }

               int batchCount = 0;
               boolean timedOut = false;
               long initTime = System.currentTimeMillis();
               long endTime = initTime + (long)(this.configBean.maxBatchWaitTimeSecs * 1000);

               while(batchCount < batchSize && !timedOut) {
                  this.pollForExceptions();

                  try {
                     RecordOffset recordOffset = (RecordOffset)this.recordQueue.poll(1L, TimeUnit.SECONDS);
                     if (recordOffset != null) {
                        if (recordOffset.getRecord() instanceof EventRecord) {
                           ((Source.Context)this.getContext()).toEvent((EventRecord)recordOffset.getRecord());
                        } else if (recordOffset.getRecord() != this.dummyRecord) {
                           if (LOG.isTraceEnabled()) {
                              LOG.trace("Sending record to batch: {} - {}", recordOffset.getRecord(), recordOffset.getOffset());
                           }

                           batchMaker.addRecord(recordOffset.getRecord(), new String[0]);
                           recordsProduced = true;
                           ++batchCount;
                        } else {
                           recordsProduced = true;
                        }

                        ((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).fromOffset(recordOffset.getOffset());
                     }

                     timedOut = recordOffset == null && this.configBean.maxBatchWaitTimeSecs == 0 ? true : System.currentTimeMillis() > endTime;
                  } catch (InterruptedException var23) {
                     Thread.currentThread().interrupt();
                     throw new StageException(OracleErrors.ORACLE_CDC_CLIENT_07, new Object[]{var23});
                  }
               }

               totalBatchCounter += batchCount;
               recordsProduced = recordsProduced || this.sendErrors();
               this.pollForExceptions();
            }

            boolean var29;
            if (!recordsProduced && !this.sendErrors()) {
               var29 = false;
            } else {
               var29 = true;
            }

            this.pollForExceptions();
            LOG.debug("Oracle CDC Number of records in batch: {}", totalBatchCounter);
            if (this.useLocalBuffering) {
               try {
                  this.bufferedRecordsLock.lock();
                  ((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).setOldestPending(this.bufferedTransactions.computeOldestPending());
               } finally {
                  this.bufferedRecordsLock.unlock();
               }
            }

            this.offsetManager.serialize();
            if (LOG.isDebugEnabled()) {
               LOG.debug("Output offset (string): " + this.offsetManager.getCurrentOffsetString());
               LOG.debug("Output offset (entity): " + (this.offsetManager.getCurrentOffsetEntity() == null ? "<null>" : ((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).toString()));
            }

            return this.offsetManager.getCurrentOffsetString();
         } else {
            LOG.info("Shutdown in progress. Ignoring resume after produce halt...");
            return lastSourceOffset;
         }
      } else {
         LOG.info("Shutdown in progress. Ignoring produce Active control...");
         return lastSourceOffset;
      }
   }

   private boolean sendErrors() {
      boolean recordsProduced = false;
      recordsProduced = recordsProduced || this.handleErrors(this.errorRecords.iterator(), (r) -> {
         ((Source.Context)this.getContext()).toError(r.getRecord(), JdbcErrors.JDBC_85, new Object[]{r.getErrorString(), r.getRecord().getHeader().getAttribute("oracle.cdc.table")});
      });
      recordsProduced = recordsProduced || this.handleErrors(this.unparseable.iterator(), (r) -> {
         try {
            this.onError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_17, r);
         } catch (StageException var3) {
            this.addToStageExceptionsQueue(var3);
         } catch (NullPointerException var4) {
            this.addToStageExceptionsQueue(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_17, new Object[]{r, var4}));
         }

      });
      recordsProduced = recordsProduced || this.handleErrors(this.expiredRecords.iterator(), (r) -> {
         ((Source.Context)this.getContext()).toError(r.getRecord(), OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_18, new Object[]{r.getTxnId(), r.getTxnStartTime()});
      });
      recordsProduced = recordsProduced || this.handleErrors(this.otherErrors.iterator(), (r) -> {
         try {
            this.onError(r.getError(), r.getThrowable());
         } catch (StageException var3) {
            this.addToStageExceptionsQueue(var3);
         } catch (NullPointerException var4) {
            this.addToStageExceptionsQueue(new StageException(r.getError(), new Object[]{r.getThrowable(), var4}));
         }

      });
      return recordsProduced;
   }

   private <E> boolean handleErrors(Iterator<E> iterator, Consumer<E> consumerMethod) {
      boolean recordsProduced = false;

      while(iterator.hasNext()) {
         ++this.errorsInSink;
         recordsProduced = true;
         E e = iterator.next();
         iterator.remove();
         consumerMethod.accept(e);
      }

      return recordsProduced;
   }

   private void pollForExceptions() throws Exception {
      Exception exception = (Exception)this.asynchronousExceptions.poll();
      if (exception != null) {
         throw exception;
      }
   }

   private void startGeneratorThread() throws OracleCDCUnrecoverableException {
      OracleCDCConstants.RetryPolicy policy = OracleCDCConstants.RetryPolicy.START_GENERATOR_THREAD;
      int iteration = 0;

      while(true) {
         if ((long)iteration < policy.getBackoffRetries() && !((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
            if (iteration > 0) {
               long sleepTime = policy.time((long)iteration);

               try {
                  LOG.debug("Recovering Generation Task... Waiting {} milliseconds before retry {} out of {}", new Object[]{sleepTime, iteration, policy.getBackoffRetries() - 1L});
                  Thread.sleep(sleepTime);
               } catch (InterruptedException var6) {
                  Thread.currentThread().interrupt();
               }
            }

            if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
               try {
                  LOG.debug("Recovering Generation Task... Try {} out of {}", iteration, policy.getBackoffRetries() - 1L);
                  this.createGeneratorThread();
                  if (this.getLogMinerWorkerState().isGenerationStarted()) {
                     return;
                  }
               } catch (OracleCDCUnrecoverableException | OracleCDCRecoverableException var7) {
                  if ((long)(iteration + 1) == policy.getBackoffRetries()) {
                     LOG.error("Error while recovering Generation Task. Try {} out of {}", new Object[]{iteration, policy.getBackoffRetries() - 1L, var7});
                     throw new OracleCDCUnrecoverableException(var7);
                  }

                  LOG.warn("Generation Task recovery failure {} out of {}", new Object[]{iteration, policy.getBackoffRetries() - 1L, var7});
               }

               ++iteration;
               continue;
            }

            LOG.info("Shutdown in progress. Ignoring starting Generator Task request...");
            return;
         }

         return;
      }
   }

   private void createGeneratorThread() throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      OracleCDCOffset offset = null;
      LocalDateTime startTimestamp = null;
      LocalDateTime endTimestamp = null;
      boolean logMinerStarted = false;

      try {
         if (!((OracleCDCOffset)this.offsetManager.getCurrentOffsetEntity()).isEmpty()) {
            offset = new OracleCDCOffset();
            offset.fromOffset((OracleCDCOffsetVersion2)this.offsetManager.getCurrentOffsetEntity());
            if (offset.getMode().equals("uncommitted")) {
               if (!this.useLocalBuffering) {
                  throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_05, new Object[0]));
               }

               if (this.recoveryOffset.isInitialized() && this.recoveryOffset.getTimestamp() != null) {
                  if (this.recoveryOffset.getTimestamp().isBefore(offset.getTimestamp())) {
                     LOG.debug("Using starting timestamp from recovery offset: " + this.recoveryOffset.getTimestamp() + " - " + offset.getTimestamp());
                     startTimestamp = this.recoveryOffset.getTimestamp().minusSeconds(this.configBean.txnWindow);
                     LOG.debug("Setting starting timestamp to: " + this.recoveryOffset.getTimestamp());
                  } else {
                     LOG.debug("Using starting timestamp from standard offset (compare): " + this.recoveryOffset.getTimestamp() + " - " + offset.getTimestamp());
                     startTimestamp = offset.getTimestamp().minusSeconds(this.configBean.txnWindow);
                     LOG.debug("Setting starting timestamp to: " + this.recoveryOffset.getTimestamp());
                  }
               } else {
                  LOG.debug("Using starting timestamp from standard offset (not initialized): " + this.recoveryOffset.getTimestamp() + " - " + offset.getTimestamp());
                  startTimestamp = offset.getTimestamp().minusSeconds(this.configBean.txnWindow);
                  LOG.debug("Setting starting timestamp to: " + this.recoveryOffset.getTimestamp());
               }
            } else {
               if (this.useLocalBuffering) {
                  throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_06, new Object[0]));
               }

               LOG.debug("Using starting timestamp from common offset (compare): " + this.recoveryOffset.getTimestamp() + " - " + offset.getTimestamp());
               startTimestamp = offset.getTimestamp().minusSeconds(this.configBean.txnWindow);
               LOG.debug("Setting starting timestamp to: " + offset.getTimestamp());
            }

            LocalDateTimeWindow localDateTimeRange = this.getEndTimeForStartTime(startTimestamp);
            startTimestamp = localDateTimeRange.getLeft();
            endTimestamp = localDateTimeRange.getRight();
            offset.setTimestamp(startTimestamp);
            logMinerStarted = this.startLogMiner(startTimestamp, endTimestamp);
         } else if (this.configBean.startValue != StartValues.SCN) {
            LocalDateTime startDate;
            if (this.configBean.startValue == StartValues.DATE) {
               startDate = LocalDateTime.parse(this.configBean.startDate, this.dateTimeColumnHandler.dateFormatter);
            } else {
               startDate = this.nowAtDBTz();
            }

            LocalDateTimeWindow localDateTimeRange = this.getEndTimeForStartTime(startDate);
            startDate = localDateTimeRange.getLeft();
            endTimestamp = localDateTimeRange.getRight();
            logMinerStarted = this.startLogMiner(startDate, endTimestamp);
            offset = new OracleCDCOffset();
            offset.setMode(this.offsetMode).setTimestamp(startDate).setScn("0").setSequence(0).setTxnId("");
         } else {
            BigDecimal startCommitSCN = new BigDecimal(this.configBean.startSCN);
            LocalDateTime start = this.logMinerSession.getLocalDateTimeForSCN(startCommitSCN, 30);
            LocalDateTimeWindow localDateTimeRange = this.getEndTimeForStartTime(start);
            start = localDateTimeRange.getLeft();
            endTimestamp = localDateTimeRange.getRight();
            logMinerStarted = this.startLogMiner(start, endTimestamp);
            offset = new OracleCDCOffset();
            offset.setMode(this.offsetMode).setTimestamp(start).setScn(startCommitSCN.toPlainString()).setSequence(0).setTxnId("");
         }
      } catch (StageException var8) {
         LOG.warn("Severe error while trying to setup record Generation Task. Entering in self-recovery mode...", var8);
         this.getLogMinerWorkerState().setGenerationStarted(false);
      }

      if (logMinerStarted) {
         if (this.generationTask != null) {
            LOG.info("Cancelling existing Generation Task...");
            this.destroyGeneratorThread();
         }

         LOG.info("Starting Generation Task...");
         this.getLogMinerWorkerState().setGenerationStarted(true);
         OracleCDCOffset finalOffset = offset;
         LocalDateTime finalEndTimestamp = endTimestamp;
         boolean finalLogMinerStarted = logMinerStarted;
         this.generationTask = this.generationExecutor.submit(() -> {
            try {
               this.generateRecords(finalOffset, finalEndTimestamp, finalLogMinerStarted);
               this.getLogMinerWorkerState().setGenerationStarted(true);
               LOG.info("Generation Task finished successfully...: {}", this.generationTask.toString());
            } catch (Throwable var8) {
               LOG.info("Generation Task started with errors...: {}", this.generationTask == null ? "<unknown>" : this.generationTask.toString(), var8);
               LOG.warn("Error while producing records. Entering in self-recover mode...", var8);
               this.getLogMinerWorkerState().setGenerationStarted(false);
            } finally {
               this.getLogMinerWorkerState().setGenerationStarted(false);
               if (this.generationTask != null) {
                  LOG.info("Cancelling finished Generation Task...");
                  this.destroyGeneratorThread();
               }

            }

         });
         LOG.info("Generation Task started successfully...: {}", this.generationTask);
      }

   }

   private void destroyGeneratorThread() {
      if (this.generationTask != null) {
         try {
            try {
               if (this.getLogMinerWorkerState().getResultSet() != null && !this.getLogMinerWorkerState().getResultSet().isClosed()) {
                  this.getLogMinerWorkerState().getResultSet().close();
               }
            } catch (SQLException var8) {
               LOG.warn("Unable to destroy mining result set", var8);
            }

            try {
               if (this.logMinerSession != null && this.logMinerSession.getQueryContentStatement() != null) {
                  this.logMinerSession.getQueryContentStatement().cancel();
               }

               this.getLogMinerWorkerState().setResultSet(null);
            } catch (SQLException var7) {
               LOG.warn("Unable to destroy mining statement", var7);
            }

            LOG.info("Cancelling Generation Task...{}", this.generationTask == null ? "<unknown>" : this.generationTask.toString());
            this.generationTask.cancel(true);
            LOG.info("Generation Task cancelled successfully...: {}", this.generationTask == null ? "<unknown>" : this.generationTask.toString());
         } catch (Exception var9) {
            LOG.warn("Generation Task cancelled with errors...: {}", this.generationTask == null ? "<unknown>" : this.generationTask.toString(), var9);
         } finally {
            this.getLogMinerWorkerState().setGenerationStarted(false);
         }
      }

   }

   private boolean startLogMiner(LocalDateTime startDate, LocalDateTime endDate) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      boolean preloadDictionary = this.configBean.dictionary == DictionaryValues.DICT_FROM_REDO_LOGS;
      return this.startLogMiner(startDate, endDate, preloadDictionary);
   }

   private boolean startLogMiner(LocalDateTime start, LocalDateTime end, boolean preloadDictionary) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      return preloadDictionary && !this.logMinerSession.preloadDictionary(start) ? false : this.logMinerSession.start(start, end);
   }

   private void generateRecords(OracleCDCOffset startingOffset, LocalDateTime endTime, boolean logMinerStarted) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      this.getLogMinerWorkerState().setGenerationStarted(true);
      LOG.info("Starting records generation work");
      LOG.debug("Starting generate records with: " + startingOffset.getTimestamp() + " - " + endTime);
      this.getLogMinerWorkerState().setError(false);
      this.getLogMinerWorkerState().setShutdownRequested(false);
      this.getLogMinerWorkerState().setLastFetchTime(-1L);
      this.getLogMinerWorkerState().setFlushing(false);
      StringBuilder sqlRedoBuilder = new StringBuilder();
      LogMinerResultSetWrapper resultSet = null;
      LocalDateTime startTime = this.adjustStartTime(startingOffset.getTimestamp());
      LastCommitOffset lastCommitOffset = new LastCommitOffset(new BigDecimal(startingOffset.getScn()), startingOffset.getSequence(), startingOffset.getTxnId(), startingOffset.getTimestamp());
      if (!logMinerStarted) {
         LocalDateTimeWindow localDateTimeRange = this.getEndTimeForStartTime(startTime);
         startTime = localDateTimeRange.getLeft();
         endTime = localDateTimeRange.getRight();
      }

      boolean sessionWindowInCurrent = this.inSessionWindowCurrent(startTime, endTime);
      LOG.debug("Starting generate records loop with: " + startTime + " - " + endTime);

      while(!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
         LogMinerQueue fetchQueue;
         LocalDateTimeWindow localDateTimeRange;
         Object errorCode;
         Throwable cause;
         label2160: {
            label2190: {
               this.getLogMinerWorkerState().setFlushing(false);
               Set processedTransactions = new HashSet();
               Set analyzedTransactions = new HashSet();
               Set acceptedTransactions = new HashSet();
               this.getLogMinerWorkerState().setError(false);
               this.getLogMinerWorkerState().setGenerationStarted(true);
               if (logMinerStarted) {
                  label2183: {
                     fetchQueue = null;
                     boolean var77 = false;

                     label2163: {
                        try {
                           var77 = true;
                           OracleCDCOffset offset = new OracleCDCOffset();
                           offset.setMode(this.offsetMode).setTimestamp(startTime).setScn(lastCommitOffset.getScn().toPlainString()).setSequence(lastCommitOffset.getSequence()).setTxnId(lastCommitOffset.getTxnId());
                           this.recordQueue.put(new RecordOffset(this.dummyRecord, offset));
                           this.getStageState().onInitWindow(startTime, endTime, lastCommitOffset.getScn(), lastCommitOffset.getSequence(), sessionWindowInCurrent);
                           this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
                           int appliedFetchSize = sessionWindowInCurrent ? this.configBean.fetchSizeLatest : this.configBean.jdbcFetchSize;
                           resultSet = this.useLocalBuffering ? this.logMinerSession.queryContent(startTime, endTime, appliedFetchSize) : this.logMinerSession.queryContent(startTime, endTime, lastCommitOffset.getScn(), lastCommitOffset.getSequence(), appliedFetchSize);
                           resultSet.setFetchSize(appliedFetchSize);
                           this.getLogMinerWorkerState().setResultSet(resultSet);
                           LOG.debug("Starting generate records result set loop with: " + startTime + " - " + endTime);
                           long timerStart = System.currentTimeMillis();
                           long timerRecords = 0L;
                           if (this.continuousMine) {
                              fetchQueue = FetchValues.DIRECT.openQueue(resultSet, this.configBean.fetchOverflow);
                           } else {
                              fetchQueue = this.configBean.fetchStrategy.openQueue(resultSet, this.configBean.fetchOverflow);
                           }

                           int fetchQueueSize = 0;
                           long bufferedRecordsSize;
                           if (!this.continuousMine) {
                              long cacheStart = System.currentTimeMillis();
                              int cacheProgress = 0;
                              LOG.info("Oracle CDC fetch tracking: starting records caching...");

                              while(true) {
                                 if (!resultSet.next() || ((Source.Context)this.getContext()).isStopped() || this.getLogMinerWorkerState().isShutdownRequested()) {
                                    bufferedRecordsSize = System.currentTimeMillis();
                                    LOG.debug("Oracle CDC fetch tracking: finished records fetching: {}", bufferedRecordsSize - cacheStart);
                                    LOG.debug("Oracle CDC fetch tracking: current fetch queue size: {}", fetchQueueSize);
                                    LOG.debug("Oracle CDC fetch tracking: current error sink size: {}", this.errorsInSink);

                                    try {
                                       boolean isSessionIntegrityGuaranteed = this.logMinerSession.isSessionIntegrityGuaranteed();
                                       if (!isSessionIntegrityGuaranteed) {
                                          LOG.debug("Session Integrity check failed: {} - {}", startTime.format(this.traceDateFormatter), endTime.format(this.traceDateFormatter));
                                          LOG.info("LogMiner session integrity cannot be guaranteed. There is at least one online redo log that could have been rotated while mining it. Retrying process for the current mining window...");
                                          this.sleepCurrentThread(this.configBean.windowWaitTime);
                                          this.logMinerSession.reset();
                                          var77 = false;
                                          break label2190;
                                       }

                                       if (this.configBean.fetchStrategy == FetchValues.DIRECT) {
                                          if (resultSet != null && !resultSet.isClosed()) {
                                             try {
                                                resultSet.close();
                                             } catch (Exception var183) {
                                             }
                                          }

                                          resultSet = this.useLocalBuffering ? this.logMinerSession.queryContent(startTime, endTime, appliedFetchSize) : this.logMinerSession.queryContent(startTime, endTime, lastCommitOffset.getScn(), lastCommitOffset.getSequence(), appliedFetchSize);
                                          resultSet.setFetchSize(appliedFetchSize);
                                          this.getLogMinerWorkerState().setResultSet(resultSet);
                                          fetchQueue = this.configBean.fetchStrategy.openQueue(resultSet, this.configBean.fetchOverflow);
                                       }
                                       break;
                                    } catch (OracleCDCRecoverableException var200) {
                                       LOG.error("Triggering LogMiner session self-recovery mode due to session integrity check failure.");
                                       this.addToStageExceptionsQueue(var200);
                                       var77 = false;
                                       break label2160;
                                    }
                                 }

                                 ++fetchQueueSize;
                                 LogMinerRecord logMinerRecord = resultSet.getRecord();
                                 if (fetchQueue.getLast() != null && logMinerRecord.getScn().compareTo(fetchQueue.getLast().getScn()) < 0) {
                                    LOG.warn(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_12, new Object[]{startTime, endTime, fetchQueue.getLast().toString(), logMinerRecord}));
                                 } else {
                                    fetchQueue.setLast(logMinerRecord);
                                 }

                                 LOG.trace("Enqueuing record: {}", logMinerRecord);
                                 if (this.configBean.fetchStrategy != FetchValues.DIRECT) {
                                    fetchQueue.offer(logMinerRecord);
                                 }

                                 ++cacheProgress;
                                 if (cacheProgress % 10000 == 0) {
                                    LOG.debug("Oracle CDC fetch tracking: records fetched so far... {}", cacheProgress);
                                 }
                              }
                           }

                           LogMinerRecord logMnrRecord;
                           while((logMnrRecord = fetchQueue.poll()) != null && !((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
                              this.getLogMinerWorkerState().setLastFetchTime(System.currentTimeMillis());
                              this.getLogMinerWorkerState().setFlushing(false);
                              ++timerRecords;
                              LOG.trace("Reading record {}", logMnrRecord);
                              this.getStageState().onNewRecordProcessed(logMnrRecord);
                              sqlRedoBuilder.append(logMnrRecord.getSqlRedo());
                              if (logMnrRecord.isEndOfRecord()) {
                                 this.getStageState().onNewOperation(logMnrRecord);
                                 String sqlRedo = sqlRedoBuilder.toString();
                                 sqlRedoBuilder.setLength(0);
                                 TransactionIdKey key = new TransactionIdKey(logMnrRecord.getXID());
                                 bufferedRecordsSize = 0L;
                                 long totRecs = 0L;
                                 this.bufferedRecordsLock.lock();

                                 try {
                                    if (!processedTransactions.contains(key)) {
                                       this.getStageState().getTransactionsProcessed().incrementAndGet();
                                       processedTransactions.add(key);
                                    }

                                    if (this.useLocalBuffering && this.bufferedTransactions.containsKey(key) && this.bufferedTransactions.get(key).contains(new RecordSequence(null, sqlRedo, 0, logMnrRecord.getOperationCode(), logMnrRecord.getRsId(), logMnrRecord.getSsn().toString(), logMnrRecord.getRowId(), null))) {
                                       if (LOG.isDebugEnabled()) {
                                          LOG.debug("Discarding LogMiner entry as it is already buffered: {}", logMnrRecord);
                                       }

                                       this.getStageState().getOperationsDiscardedDuplicate().incrementAndGet();
                                       BufferedTransactionsManager.TransactionInfo records = this.bufferedTransactions.get(key);
                                       if (records != null) {
                                          records.setTxnLastScn(logMnrRecord.getScn());
                                          records.setTxnLastTime(logMnrRecord.getLocalDateTime());
                                       }
                                       continue;
                                    }

                                    bufferedRecordsSize = (long)this.bufferedTransactions.size();
                                    totRecs = this.bufferedTransactions.getCardinal();
                                    this.getStageState().onSizesUpdate(bufferedRecordsSize, totRecs);
                                 } finally {
                                    this.bufferedRecordsLock.unlock();
                                 }

                                 if (LOG.isTraceEnabled()) {
                                    LOG.trace("Num Active Txns = {} Total Cached Records = {} Commit SCN = {}, SCN = {}, Operation = {}, Txn Id = {}, Timestamp = {}, Row Id = {}, Redo SQL = {}", new Object[]{bufferedRecordsSize, totRecs, logMnrRecord.getCommitSCN() == null ? "" : logMnrRecord.getCommitSCN().toPlainString(), logMnrRecord.getScn().toPlainString(), logMnrRecord.getOperationCode(), logMnrRecord.getXID(), logMnrRecord.getLocalDateTime(), logMnrRecord.getRowId(), sqlRedo});
                                 }

                                 switch (OracleCDCOperation.fromOpCode(logMnrRecord.getOperationCode())) {
                                    case INSERT:
                                    case DELETE:
                                    case UPDATE:
                                    case SELECT_FOR_UPDATE:
                                    case LOB_WRITE:
                                    case LOB_TRIM:
                                    case LOB_ERASE:
                                       if (this.configBean.lobsEnabled || !OracleCDCOperation.isLobOperation(logMnrRecord.getOperationCode())) {
                                          this.doDataOperation(analyzedTransactions, acceptedTransactions, key, logMnrRecord, sqlRedo, lastCommitOffset);
                                          break;
                                       }
                                    case COMMIT:
                                    case ROLLBACK:
                                       this.getLogMinerWorkerState().setFlushing(true);

                                       try {
                                          this.doControlOperation(analyzedTransactions, acceptedTransactions, key, logMnrRecord, lastCommitOffset);
                                          break;
                                       } finally {
                                          this.getLogMinerWorkerState().setFlushing(false);
                                       }
                                    case DDL:
                                       this.doDictionaryOperation(logMnrRecord, sqlRedo);
                                       break;
                                    case UNSUPPORTED:
                                       this.doUnsupportedOperation(logMnrRecord, sqlRedo);
                                 }

                                 this.getStageState().onEndOperation(lastCommitOffset.getScn(), lastCommitOffset.getSequence(), lastCommitOffset.getTxnId());
                                 this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
                              }
                           }

                           long timerEnd = System.currentTimeMillis();
                           if (LOG.isTraceEnabled()) {
                              LOG.trace("Read {} records in {} milliseconds for time range {} to {}", new Object[]{timerRecords, timerEnd - timerStart, startTime, endTime});
                              var77 = false;
                           } else {
                              var77 = false;
                           }
                           break label2163;
                        } catch (Exception var202) {
                           this.handleRecordGenerationExceptions(var202);
                           var77 = false;
                        } finally {
                           if (var77) {
                              this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());

                              try {
                                 if (fetchQueue != null) {
                                    fetchQueue.close();
                                    fetchQueue = null;
                                 }

                                 if (resultSet != null && !resultSet.isClosed()) {
                                    resultSet.close();
                                 }

                                 if (this.logMinerSession != null && this.logMinerSession.getQueryContentStatement() != null) {
                                    this.logMinerSession.getQueryContentStatement().cancel();
                                 }

                                 this.getLogMinerWorkerState().setResultSet(null);
                              } catch (SQLRecoverableException var163) {
                                 LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var163);
                              } catch (IOException var164) {
                                 LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var164);
                              } catch (SQLException var165) {
                                 LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var165);
                              }

                              if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
                                 try {
                                    if (this.getLogMinerWorkerState().isError()) {
                                       try {
                                          this.recoverLogMinerSession();
                                       } catch (OracleCDCUnrecoverableException var184) {
                                          LOG.error("Error regenerating LogMine session", var184);
                                          cause = var184.getCause();
                                          if (cause instanceof StageException) {
                                             this.addToStageExceptionsQueue((StageException)cause);
                                          } else {
                                             errorCode = cause instanceof SQLException ? OracleErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause) : JdbcErrors.JDBC_00;
                                             this.addToStageExceptionsQueue(new StageException((ErrorCode)errorCode, new Object[]{cause}));
                                          }
                                       } catch (StageException var185) {
                                          LOG.error("Severe error regenerating LogMine session", var185);
                                          this.addToStageExceptionsQueue(var185);
                                       }
                                    } else {
                                       this.discardOldUncommitted(startTime);
                                       if (this.continuousMine) {
                                          try {
                                             this.logMinerSession.close();
                                          } catch (OracleCDCRecoverableException var162) {
                                             LOG.warn("Error while attempting to close the current LogMinerSession. Can be ignored.", var162);
                                          }
                                       }

                                       this.sleepCurrentThread(this.configBean.windowWaitTime);
                                       startTime = this.adjustStartTime(endTime);
                                       localDateTimeRange = this.getEndTimeForStartTime(startTime);
                                       startTime = localDateTimeRange.getLeft();
                                       endTime = localDateTimeRange.getRight();
                                    }
                                 } catch (StageException var186) {
                                    LOG.error(ErrorLogFormatter.formatException(var186.getErrorCode(), var186, var186.getParams()));
                                    this.addToStageExceptionsQueue(var186);
                                 }
                              } else {
                                 LOG.warn("Ignoring LogMiner worker cleanup actions as pipeline is finishing");
                              }

                           }
                        }

                        this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());

                        try {
                           if (fetchQueue != null) {
                              fetchQueue.close();
                              fetchQueue = null;
                           }

                           if (resultSet != null && !resultSet.isClosed()) {
                              resultSet.close();
                           }

                           if (this.logMinerSession != null && this.logMinerSession.getQueryContentStatement() != null) {
                              this.logMinerSession.getQueryContentStatement().cancel();
                           }

                           this.getLogMinerWorkerState().setResultSet(null);
                        } catch (SQLRecoverableException var175) {
                           LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var175);
                        } catch (IOException var176) {
                           LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var176);
                        } catch (SQLException var177) {
                           LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var177);
                        }

                        if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
                           try {
                              if (this.getLogMinerWorkerState().isError()) {
                                 try {
                                    this.recoverLogMinerSession();
                                 } catch (OracleCDCUnrecoverableException var194) {
                                    LOG.error("Error regenerating LogMine session", var194);
                                    cause = var194.getCause();
                                    if (cause instanceof StageException) {
                                       this.addToStageExceptionsQueue((StageException)cause);
                                    } else {
                                       errorCode = cause instanceof SQLException ? OracleErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause) : JdbcErrors.JDBC_00;
                                       this.addToStageExceptionsQueue(new StageException((ErrorCode)errorCode, new Object[]{cause}));
                                    }
                                 } catch (StageException var195) {
                                    LOG.error("Severe error regenerating LogMine session", var195);
                                    this.addToStageExceptionsQueue(var195);
                                 }
                              } else {
                                 this.discardOldUncommitted(startTime);
                                 if (this.continuousMine) {
                                    try {
                                       this.logMinerSession.close();
                                    } catch (OracleCDCRecoverableException var174) {
                                       LOG.warn("Error while attempting to close the current LogMinerSession. Can be ignored.", var174);
                                    }
                                 }

                                 this.sleepCurrentThread(this.configBean.windowWaitTime);
                                 startTime = this.adjustStartTime(endTime);
                                 localDateTimeRange = this.getEndTimeForStartTime(startTime);
                                 startTime = localDateTimeRange.getLeft();
                                 endTime = localDateTimeRange.getRight();
                              }
                           } catch (StageException var196) {
                              LOG.error(ErrorLogFormatter.formatException(var196.getErrorCode(), var196, var196.getParams()));
                              this.addToStageExceptionsQueue(var196);
                           }
                           break label2183;
                        }

                        LOG.warn("Ignoring LogMiner worker cleanup actions as pipeline is finishing");
                        break label2183;
                     }

                     this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());

                     try {
                        if (fetchQueue != null) {
                           fetchQueue.close();
                           fetchQueue = null;
                        }

                        if (resultSet != null && !resultSet.isClosed()) {
                           resultSet.close();
                        }

                        if (this.logMinerSession != null && this.logMinerSession.getQueryContentStatement() != null) {
                           this.logMinerSession.getQueryContentStatement().cancel();
                        }

                        this.getLogMinerWorkerState().setResultSet(null);
                     } catch (SQLRecoverableException var179) {
                        LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var179);
                     } catch (IOException var180) {
                        LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var180);
                     } catch (SQLException var181) {
                        LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var181);
                     }

                     if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
                        try {
                           if (this.getLogMinerWorkerState().isError()) {
                              try {
                                 this.recoverLogMinerSession();
                              } catch (OracleCDCUnrecoverableException var197) {
                                 LOG.error("Error regenerating LogMine session", var197);
                                 cause = var197.getCause();
                                 if (cause instanceof StageException) {
                                    this.addToStageExceptionsQueue((StageException)cause);
                                 } else {
                                    errorCode = cause instanceof SQLException ? OracleErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause) : JdbcErrors.JDBC_00;
                                    this.addToStageExceptionsQueue(new StageException((ErrorCode)errorCode, new Object[]{cause}));
                                 }
                              } catch (StageException var198) {
                                 LOG.error("Severe error regenerating LogMine session", var198);
                                 this.addToStageExceptionsQueue(var198);
                              }
                           } else {
                              this.discardOldUncommitted(startTime);
                              if (this.continuousMine) {
                                 try {
                                    this.logMinerSession.close();
                                 } catch (OracleCDCRecoverableException var178) {
                                    LOG.warn("Error while attempting to close the current LogMinerSession. Can be ignored.", var178);
                                 }
                              }

                              this.sleepCurrentThread(this.configBean.windowWaitTime);
                              startTime = this.adjustStartTime(endTime);
                              localDateTimeRange = this.getEndTimeForStartTime(startTime);
                              startTime = localDateTimeRange.getLeft();
                              endTime = localDateTimeRange.getRight();
                           }
                        } catch (StageException var199) {
                           LOG.error(ErrorLogFormatter.formatException(var199.getErrorCode(), var199, var199.getParams()));
                           this.addToStageExceptionsQueue(var199);
                        }
                     } else {
                        LOG.warn("Ignoring LogMiner worker cleanup actions as pipeline is finishing");
                     }
                  }
               }

               if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
                  try {
                     boolean preloadDictionary = this.configBean.dictionary == DictionaryValues.DICT_FROM_REDO_LOGS && (this.continuousMine || this.getLogMinerWorkerState().isError());
                     logMinerStarted = this.startLogMiner(startTime, endTime, preloadDictionary);
                     endTime = this.logMinerSession.getEndTime();
                     sessionWindowInCurrent = this.inSessionWindowCurrent(startTime, endTime);
                     if (!logMinerStarted) {
                        LOG.info("Could not start LogMiner session ({}, {}). Sleep thread and retry...", startTime, endTime);
                        this.sleepCurrentThread(this.configBean.windowWaitTime);
                     }
                  } catch (OracleCDCUnrecoverableException var193) {
                     String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var193);
                     LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_00, var193, new Object[]{errorInformation}));
                     this.addToStageExceptionsQueue(new StageException(OracleErrors.ORACLE_CDC_CLIENT_INIT_00, new Object[]{errorInformation, var193}));
                  }
                  continue;
               }

               LOG.warn("Ignoring LogMiner worker resume actions as pipeline is finishing");
               continue;
            }

            this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());

            try {
               if (fetchQueue != null) {
                  fetchQueue.close();
                  fetchQueue = null;
               }

               if (resultSet != null && !resultSet.isClosed()) {
                  resultSet.close();
               }

               if (this.logMinerSession != null && this.logMinerSession.getQueryContentStatement() != null) {
                  this.logMinerSession.getQueryContentStatement().cancel();
               }

               this.getLogMinerWorkerState().setResultSet(null);
            } catch (SQLRecoverableException var171) {
               LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var171);
            } catch (IOException var172) {
               LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var172);
            } catch (SQLException var173) {
               LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var173);
            }

            if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
               try {
                  if (this.getLogMinerWorkerState().isError()) {
                     try {
                        this.recoverLogMinerSession();
                     } catch (OracleCDCUnrecoverableException var190) {
                        LOG.error("Error regenerating LogMine session", var190);
                        cause = var190.getCause();
                        if (cause instanceof StageException) {
                           this.addToStageExceptionsQueue((StageException)cause);
                        } else {
                           errorCode = cause instanceof SQLException ? OracleErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause) : JdbcErrors.JDBC_00;
                           this.addToStageExceptionsQueue(new StageException((ErrorCode)errorCode, new Object[]{cause}));
                        }
                     } catch (StageException var191) {
                        LOG.error("Severe error regenerating LogMine session", var191);
                        this.addToStageExceptionsQueue(var191);
                     }
                  } else {
                     this.discardOldUncommitted(startTime);
                     if (this.continuousMine) {
                        try {
                           this.logMinerSession.close();
                        } catch (OracleCDCRecoverableException var170) {
                           LOG.warn("Error while attempting to close the current LogMinerSession. Can be ignored.", var170);
                        }
                     }

                     this.sleepCurrentThread(this.configBean.windowWaitTime);
                     startTime = this.adjustStartTime(endTime);
                     localDateTimeRange = this.getEndTimeForStartTime(startTime);
                     startTime = localDateTimeRange.getLeft();
                     endTime = localDateTimeRange.getRight();
                  }
               } catch (StageException var192) {
                  LOG.error(ErrorLogFormatter.formatException(var192.getErrorCode(), var192, var192.getParams()));
                  this.addToStageExceptionsQueue(var192);
               }
               break;
            }

            LOG.warn("Ignoring LogMiner worker cleanup actions as pipeline is finishing");
            break;
         }

         this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());

         try {
            if (fetchQueue != null) {
               fetchQueue.close();
               fetchQueue = null;
            }

            if (resultSet != null && !resultSet.isClosed()) {
               resultSet.close();
            }

            if (this.logMinerSession != null && this.logMinerSession.getQueryContentStatement() != null) {
               this.logMinerSession.getQueryContentStatement().cancel();
            }

            this.getLogMinerWorkerState().setResultSet(null);
         } catch (SQLRecoverableException var167) {
            LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var167);
         } catch (IOException var168) {
            LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var168);
         } catch (SQLException var169) {
            LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var169);
         }

         if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
            try {
               if (this.getLogMinerWorkerState().isError()) {
                  try {
                     this.recoverLogMinerSession();
                  } catch (OracleCDCUnrecoverableException var187) {
                     LOG.error("Error regenerating LogMine session", var187);
                     cause = var187.getCause();
                     if (cause instanceof StageException) {
                        this.addToStageExceptionsQueue((StageException)cause);
                     } else {
                        errorCode = cause instanceof SQLException ? OracleErrorCodeRetriever.getInstance().getErrorCodeFromException((SQLException)cause) : JdbcErrors.JDBC_00;
                        this.addToStageExceptionsQueue(new StageException((ErrorCode)errorCode, new Object[]{cause}));
                     }
                  } catch (StageException var188) {
                     LOG.error("Severe error regenerating LogMine session", var188);
                     this.addToStageExceptionsQueue(var188);
                  }
               } else {
                  this.discardOldUncommitted(startTime);
                  if (this.continuousMine) {
                     try {
                        this.logMinerSession.close();
                     } catch (OracleCDCRecoverableException var166) {
                        LOG.warn("Error while attempting to close the current LogMinerSession. Can be ignored.", var166);
                     }
                  }

                  this.sleepCurrentThread(this.configBean.windowWaitTime);
                  startTime = this.adjustStartTime(endTime);
                  localDateTimeRange = this.getEndTimeForStartTime(startTime);
                  startTime = localDateTimeRange.getLeft();
                  endTime = localDateTimeRange.getRight();
               }
            } catch (StageException var189) {
               LOG.error(ErrorLogFormatter.formatException(var189.getErrorCode(), var189, var189.getParams()));
               this.addToStageExceptionsQueue(var189);
            }
            break;
         }

         LOG.warn("Ignoring LogMiner worker cleanup actions as pipeline is finishing");
         break;
      }

      this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
   }

   private void handleRecordGenerationExceptions(Exception handledException) {
      try {
         throw handledException;
      } catch (OracleCDCRecoverableException var3) {
         this.getLogMinerWorkerState().setError(true);
         LOG.warn(OracleCDCSourceMessage.ORACLE_CDC_RECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var3);
      } catch (OracleCDCUnrecoverableException var4) {
         this.getLogMinerWorkerState().setError(true);
         LOG.warn(OracleCDCSourceMessage.ORACLE_CDC_UNRECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var4);
         this.addToStageExceptionsQueue(new OracleCDCRecoverableException(var4));
      } catch (SQLRecoverableException var5) {
         this.getLogMinerWorkerState().setError(true);
         LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage(), var5);
      } catch (SQLException var6) {
         this.getLogMinerWorkerState().setError(true);
         LOG.warn(OracleCDCSourceMessage.SQL_EXCEPTION_MESSAGE.getMessage(), var6);
      } catch (StageException var7) {
         this.getLogMinerWorkerState().setError(true);
         LOG.warn(OracleCDCSourceMessage.STAGE_EXCEPTION_MESSAGE.getMessage(), var7);
         this.addToStageExceptionsQueue(var7);
      } catch (InterruptedException var8) {
         this.getLogMinerWorkerState().setError(true);
         LOG.warn(OracleCDCSourceMessage.INTERRUPTED_EXCEPTION_MESSAGE.getMessage(), var8);
         Thread.currentThread().interrupt();
      } catch (Exception var9) {
         this.getLogMinerWorkerState().setError(true);
         LOG.error(OracleCDCSourceMessage.EXCEPTION_MESSAGE.getMessage(), var9);
         this.addToStageExceptionsQueue(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{String.format("Action: %s - Message: %s", "Generate records (Exception)", var9.getMessage())}));
      }

   }

   private void doDataOperation(Set analyzedTransactions, Set acceptedTransactions, TransactionIdKey key, LogMinerRecord logMnrRecord, String sqlRedo, LastCommitOffset lastCommitOffset) throws InterruptedException, OracleCDCUnrecoverableException {
      this.logMinerSession.resetMode = false;
      if (!analyzedTransactions.contains(key)) {
         this.getStageState().getTransactionsAnalyzed().incrementAndGet();
         analyzedTransactions.add(key);
      }

      this.getStageState().getOperationsAnalyzedDML().incrementAndGet();
      boolean accepted;
      if (this.useLocalBuffering) {
         accepted = this.updateBufferedTransaction(key, logMnrRecord, sqlRedo);
         if (LOG.isTraceEnabled()) {
            LOG.trace("Got buffered record: " + accepted + " - " + key.toString() + " - " + logMnrRecord);
         }

         if (accepted) {
            this.getStageState().getOperationsAcceptedDML().incrementAndGet();
         }
      } else {
         accepted = this.enqueueRecord(logMnrRecord, sqlRedo, lastCommitOffset.getScn(), lastCommitOffset.getSequence());
         if (accepted) {
            this.getStageState().getOperationsAcceptedDML().incrementAndGet();
         }

         if (accepted) {
            lastCommitOffset.setScn(logMnrRecord.getCommitSCN());
            lastCommitOffset.setSequence(logMnrRecord.getSequence());
            lastCommitOffset.setTxnId(logMnrRecord.getXID());
            lastCommitOffset.setLocalDateTime(logMnrRecord.getLocalDateTime());
            this.getStageState().getLastOperationTime().set(logMnrRecord.getLocalDateTime());
         }
      }

      if (!accepted) {
         LOG.debug("Discarding record: SCN = {}, Redo SQL = '{}'", logMnrRecord.getScn().toPlainString(), sqlRedo);
      } else if (!acceptedTransactions.contains(key)) {
         this.getStageState().getTransactionsAccepted().incrementAndGet();
         acceptedTransactions.add(key);
      }

   }

   private void doControlOperation(Set analyzedTransactions, Set acceptedTransactions, TransactionIdKey key, LogMinerRecord logMnrRecord, LastCommitOffset lastCommitOffset) throws InterruptedException {
      if (!analyzedTransactions.contains(key)) {
         this.getStageState().getTransactionsAnalyzed().incrementAndGet();
         analyzedTransactions.add(key);
      }

      this.getStageState().getOperationsAnalyzedTC().incrementAndGet();
      if (logMnrRecord.getOperationCode() == OracleCDCOperation.COMMIT.getCode()) {
         this.internalSequence.set(0);
      }

      if (this.useLocalBuffering) {
         this.bufferedRecordsLock.lock();

         try {
            BufferedTransactionsManager.TransactionInfo records = this.bufferedTransactions.get(key);
            if (records != null) {
               records.setTxnLastScn(logMnrRecord.getScn());
               records.setTxnLastTime(logMnrRecord.getLocalDateTime());
            }
         } finally {
            this.bufferedRecordsLock.unlock();
         }

         int seq = this.processBufferedTransaction(key, logMnrRecord, lastCommitOffset.getScn(), lastCommitOffset.getSequence(), lastCommitOffset.getTxnId(), lastCommitOffset.getLocalDateTime(), acceptedTransactions);
         if (seq >= 0) {
            if (LOG.isTraceEnabled()) {
               LOG.trace("Got SEQ: {} ", seq);
            }

            if (lastCommitOffset.getScn().compareTo(logMnrRecord.getScn()) >= 0 && lastCommitOffset.getLocalDateTime().isAfter(logMnrRecord.getLocalDateTime())) {
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Preserving commit tag from {} - {} - {} - {} from {} - {} - {} - {}", new Object[]{lastCommitOffset.getScn(), lastCommitOffset.getSequence(), lastCommitOffset.getTxnId(), lastCommitOffset.getLocalDateTime(), logMnrRecord.getScn(), seq, logMnrRecord.getXID(), logMnrRecord.getLocalDateTime()});
               }
            } else {
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Advancing commit tag from {} - {} - {} - {} to {} - {} - {} - {}", new Object[]{lastCommitOffset.getScn(), lastCommitOffset.getSequence(), lastCommitOffset.getTxnId(), lastCommitOffset.getLocalDateTime(), logMnrRecord.getScn(), seq, logMnrRecord.getXID(), logMnrRecord.getLocalDateTime()});
               }

               lastCommitOffset.setScn(logMnrRecord.getScn());
               lastCommitOffset.setSequence(seq);
               lastCommitOffset.setTxnId(logMnrRecord.getXID());
               lastCommitOffset.setLocalDateTime(logMnrRecord.getLocalDateTime());
               this.getStageState().getLastOperationTime().set(logMnrRecord.getLocalDateTime());
            }
         }
      }

   }

   private void doDictionaryOperation(LogMinerRecord logMnrRecord, String sqlRedo) throws InterruptedException, OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      this.getStageState().getOperationsAnalyzedDDL().incrementAndGet();
      if (!((Source.Context)this.getContext()).isPreview()) {
         if (!this.generateEvent(logMnrRecord, sqlRedo)) {
            LOG.debug("Discarding record: SCN = {}, Redo SQL = '{}'", logMnrRecord.getScn().toPlainString(), sqlRedo);
         } else {
            this.getStageState().getOperationsAcceptedDDL().incrementAndGet();
         }
      } else {
         this.getStageState().getOperationsAcceptedDDL().incrementAndGet();
      }

   }

   private void sleepCurrentThread(int milliseconds) {
      if (milliseconds > 0) {
         try {
            Thread.sleep((long)milliseconds);
         } catch (InterruptedException var3) {
            Thread.currentThread().interrupt();
         }
      }

   }

   private void doUnsupportedOperation(LogMinerRecord logMnrRecord, String sqlRedo) throws StageException {
      if (this.configBean.scanUnsupportedOperations) {
         throw new StageException(JdbcErrors.JDBC_700, new Object[]{logMnrRecord.getRowId(), logMnrRecord.getTableName(), logMnrRecord});
      }
   }

   private boolean enqueueRecord(LogMinerRecord logMnrRecord, String sqlRedo, BigDecimal lastCommitSCN, int sequenceNumber) throws InterruptedException, OracleCDCUnrecoverableException {
      SchemaAndTable schemaAndTable = new SchemaAndTable(logMnrRecord.getSegOwner(), logMnrRecord.getTableName());
      if (!this.tableSchemas.containsKey(schemaAndTable)) {
         this.getStageState().getOperationsDiscardedFilter().incrementAndGet();
         return false;
      } else if (logMnrRecord.getCommitSCN().compareTo(lastCommitSCN) < 0 || logMnrRecord.getCommitSCN().compareTo(lastCommitSCN) == 0 && logMnrRecord.getSequence() < sequenceNumber) {
         this.getStageState().getOperationsDiscardedAncient().incrementAndGet();
         return false;
      } else {
         Map attributes = this.createRecordHeaderAttributes(logMnrRecord, sqlRedo);
         OracleCDCOffset offset = new OracleCDCOffset();
         offset.setMode(this.offsetMode).setTimestamp(logMnrRecord.getLocalDateTime()).setScn(logMnrRecord.getCommitSCN().toPlainString()).setSequence(logMnrRecord.getSequence()).setTxnId(logMnrRecord.getXID());

         try {
            Record record = this.generateRecord(sqlRedo, attributes, logMnrRecord.getOperationCode());
            if (record != null && !record.getEscapedFieldPaths().isEmpty()) {
               if (this.configBean.keepOriginalQuery) {
                  record.getHeader().setAttribute("oracle.cdc.query", logMnrRecord.getSqlRedo());
               }

               record.getHeader().setAttribute("oracle.cdc.sequence.internal", "" + this.internalSequence.incrementAndGet());
               this.recordQueue.put(new RecordOffset(record, offset));
            }
         } catch (OracleCDCUnrecoverableException var9) {
            if (var9.getCause() == null || !(var9.getCause() instanceof UnparseableSQLException)) {
               throw var9;
            }

            LOG.error("Parsing failed", var9);
            this.unparseable.offer(sqlRedo);
         }

         return true;
      }
   }

   private boolean updateBufferedTransaction(TransactionIdKey key, LogMinerRecord logMnrRecord, String sqlRedo) {
      SchemaAndTable schemaAndTable = new SchemaAndTable(logMnrRecord.getSegOwner(), logMnrRecord.getTableName());
      if (!this.tableSchemas.containsKey(schemaAndTable)) {
         this.getStageState().getOperationsDiscardedFilter().incrementAndGet();
         this.bufferedRecordsLock.lock();

         try {
            BufferedTransactionsManager.TransactionInfo records = this.bufferedTransactions.get(key);
            if (records != null) {
               records.setTxnLastScn(logMnrRecord.getScn());
               records.setTxnLastTime(logMnrRecord.getLocalDateTime());
            }
         } finally {
            this.bufferedRecordsLock.unlock();
         }

         return false;
      } else {
         Map attributes = this.createRecordHeaderAttributes(logMnrRecord, sqlRedo);
         this.bufferedRecordsLock.lock();

         try {
            BufferedTransactionsManager.TransactionInfo records = this.bufferedTransactions.computeIfAbsent(key, logMnrRecord);
            records.setTxnLastScn(logMnrRecord.getScn());
            records.setTxnLastTime(logMnrRecord.getLocalDateTime());
            int nextSeq = records.isEmpty() ? 1 : records.tail().getSeq() + 1;
            RecordSequence node = new RecordSequence(attributes, sqlRedo, nextSeq, logMnrRecord.getOperationCode(), logMnrRecord.getRsId(), logMnrRecord.getSsn().toString(), logMnrRecord.getRowId(), logMnrRecord.getLocalDateTime());
            if (((String)node.getHeaders().get("rollback")).equals("1") && this.useNewAddRecordsToQueue) {
               LOG.trace("Running partial rollback for record: < {} >", node);
               RecordSequence recordSequence = records.findOperationToRollback(key.getTxnId(), node.getRowId());
               if (recordSequence != null) {
                  LOG.trace("Found record for partial rollback: < {} >", recordSequence);
                  recordSequence.getHeaders().put("skip", "1");
                  recordSequence.skip();
                  if (this.configBean.bufferLocation == BufferingValues.ON_DISK) {
                     records.update(recordSequence);
                  }

                  records.removeOperationToRollback(recordSequence);
               } else {
                  LOG.trace("No matching record for partial rollback for record: < {} >", node);
               }
            } else {
               records.add(node);
            }
         } finally {
            this.bufferedRecordsLock.unlock();
         }

         return true;
      }
   }

   private int processBufferedTransaction(TransactionIdKey key, LogMinerRecord record, BigDecimal lastCommitSCN, int sequenceNumber, String lastTxnId, LocalDateTime lastLocalDateTime, Set acceptedTransactions) throws InterruptedException {
      if (!this.offset_scn_reached && record.getScn().compareTo(lastCommitSCN) >= 0) {
         this.offset_scn_reached = true;
         LOG.info("Setting flag for offset scn limit to true");
      }

      int result = -1;
      BufferedTransactionsManager.TransactionInfo records;
      if (LOG.isTraceEnabled()) {
         this.bufferedRecordsLock.lock();

         try {
            records = this.bufferedTransactions.getOrDefault(key, EMPTY_LINKED_HASHSET);
            LOG.trace("Comparing... Limit: {} - Operation: {} - Transaction: {} - Size: {} - Record SCN: {} - Last Commit SCN: {} - Record Time: {} - Last Time: {}", new Object[]{this.offset_scn_reached, record.getOperationCode(), record.getXID(), records.size(), record.getScn(), lastCommitSCN, record.getLocalDateTime(), lastLocalDateTime});
         } finally {
            this.bufferedRecordsLock.unlock();
         }

         if (record.getOperationCode() == OracleCDCOperation.ROLLBACK.getCode() || !this.offset_scn_reached && record.getScn().compareTo(lastCommitSCN) < 0 || this.offset_scn_reached && record.getScn().compareTo(lastCommitSCN) < 0 && !record.getLocalDateTime().isAfter(lastLocalDateTime)) {
            LOG.trace("Discarding: {} - {} - {}", new Object[]{this.offset_scn_reached, record.getScn().compareTo(lastCommitSCN), !record.getLocalDateTime().isAfter(lastLocalDateTime)});
         } else {
            LOG.trace("Accepting: {} - {} - {}", new Object[]{this.offset_scn_reached, record.getScn().compareTo(lastCommitSCN), !record.getLocalDateTime().isAfter(lastLocalDateTime)});
         }
      }

      if (record.getOperationCode() != OracleCDCOperation.ROLLBACK.getCode() && (this.offset_scn_reached || record.getScn().compareTo(lastCommitSCN) >= 0) && (!this.offset_scn_reached || record.getScn().compareTo(lastCommitSCN) >= 0 || record.getLocalDateTime().isAfter(lastLocalDateTime))) {
         this.bufferedRecordsLock.lock();

         try {
            records = this.bufferedTransactions.getOrDefault(key, EMPTY_LINKED_HASHSET);
            if (lastCommitSCN.equals(record.getScn()) && record.getXID().equals(lastTxnId)) {
               long recordsBefore = (long)records.size();
               this.removeProcessedRecords(records, sequenceNumber);
               long recordsAfter = (long)records.size();
               this.getStageState().getOperationsDiscardedOverlapping().addAndGet(recordsBefore - recordsAfter);
            }

            int bufferedRecordsToBeRemoved = records.size();
            if (bufferedRecordsToBeRemoved > 0) {
               this.getStageState().getOperationsAcceptedTC().incrementAndGet();
               if (!acceptedTransactions.contains(key)) {
                  this.getStageState().getTransactionsAccepted().incrementAndGet();
                  acceptedTransactions.add(key);
               }
            }

            if (LOG.isTraceEnabled()) {
               LOG.trace("Found {} records in transaction ID {}", bufferedRecordsToBeRemoved, record.getXID());
            }
         } finally {
            this.bufferedRecordsLock.unlock();
         }

         if (this.useNewAddRecordsToQueue) {
            result = this.addRecordsToQueue(record.getLocalDateTime(), record.getScn().toPlainString(), record.getXID());
         } else {
            result = this.addRecordsToQueueOLD(record.getLocalDateTime(), record.getScn().toPlainString(), record.getXID());
         }
      } else {
         if (record.getOperationCode() == OracleCDCOperation.COMMIT.getCode()) {
            LOG.info("Discarding commit because it is older that last committed transaction: Last Change: {} - {} Last Sequence: {} - {} Last Transaction: {} - {} Last Change Instant: {} - {}Transaction: {}", new Object[]{lastCommitSCN, record.getCommitSCN(), sequenceNumber, record.getSequence(), lastTxnId, record.getXID(), lastLocalDateTime, record.getLocalDateTime(), key.getTxnId()});
         }

         this.bufferedRecordsLock.lock();

         try {
            records = this.bufferedTransactions.getOrDefault(key, EMPTY_LINKED_HASHSET);
            if (!records.isEmpty()) {
               this.getStageState().getOperationsAcceptedTC().incrementAndGet();
               if (!acceptedTransactions.contains(key)) {
                  this.getStageState().getTransactionsAccepted().incrementAndGet();
                  acceptedTransactions.add(key);
               }
            }

            records.completeInserts();
            records.close();
            if (record.getOperationCode() == OracleCDCOperation.ROLLBACK.getCode()) {
               this.getStageState().getOperationsDiscardedRollback().addAndGet((long)records.size());
            } else if (record.getScn().compareTo(lastCommitSCN) < 0) {
               this.getStageState().getOperationsDiscardedObsolete().addAndGet((long)records.size());
            }

            this.bufferedTransactions.remove(key);
            LOG.debug("got rollback for {} - transaction discarded.", key.getTxnId());
         } finally {
            this.bufferedRecordsLock.unlock();
         }
      }

      return result;
   }

   private Map createRecordHeaderAttributes(LogMinerRecord record, String sqlRedo) {
      Map attributes = new HashMap();
      attributes.put("oracle.cdc.scn", record.getScn().toPlainString());
      attributes.put("oracle.cdc.user", record.getUserName());
      attributes.put("oracle.cdc.timestamp", record.getTimestamp());
      attributes.put("oracle.cdc.table", record.getTableName());
      attributes.put("SEQ", String.valueOf(record.getSequence()));
      attributes.put("oracle.cdc.xid", record.getXID());
      attributes.put("oracle.cdc.RS_ID", record.getRsId());
      attributes.put("oracle.cdc.SSN", record.getSsn().toString());
      attributes.put("schema", record.getSegOwner());
      attributes.put("rollback", String.valueOf(record.getRollback()));
      attributes.put("oracle.cdc.rowId", record.getRowId());
      attributes.put(record.getRedoValue() == null ? "-1" : "oracle.cdc.redoValue", record.getRedoValue().toPlainString());
      attributes.put(record.getUndoValue() == null ? "-1" : "oracle.cdc.undoValue", record.getUndoValue().toPlainString());
      attributes.put("oracle.cdc.precisionTimestamp", record.getPrecisionTimestamp().toString());
      attributes.put("oracle.cdc.sequence.oracle", "" + record.getSequence());
      if (this.configBean.keepOriginalQuery) {
         attributes.put("oracle.cdc.query", sqlRedo);
      }

      return attributes;
   }

   private boolean generateEvent(LogMinerRecord record, String sqlRedo) throws InterruptedException, OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      boolean sendSchema = false;
      boolean removedSchema = false;
      DDL_EVENT type = this.getDdlType(sqlRedo);
      SchemaAndTable schemaAndTable = new SchemaAndTable(record.getSegOwner(), record.getTableName());
      if (type != OracleCDCSource.DDL_EVENT.ALTER && type != OracleCDCSource.DDL_EVENT.CREATE) {
         if (type == OracleCDCSource.DDL_EVENT.DROP) {
            removedSchema = this.removeCachedSchema(schemaAndTable);
         }
      } else if (this.validateWithNameFilters(schemaAndTable)) {
         sendSchema = this.refreshCachedSchema(record.getScn(), schemaAndTable);
      }

      boolean accepted = this.tableSchemas.containsKey(schemaAndTable) || removedSchema;
      if (accepted) {
         OracleCDCOffset offset = new OracleCDCOffset();
         offset.setMode(this.offsetMode).setTimestamp(record.getLocalDateTime()).setScn(record.getScn().toPlainString()).setSequence(0).setTxnId(record.getXID());
         EventRecord event = this.createEventRecord(type, sqlRedo, schemaAndTable, offset.toString(), sendSchema, record.getTimestamp());
         this.recordQueue.put(new RecordOffset(event, offset));
      }

      this.publishLineageEvent(Collections.singleton(schemaAndTable));
      return accepted;
   }

   private boolean inSessionWindowCurrent(LocalDateTime startTime, LocalDateTime endTime) throws OracleCDCUnrecoverableException {
      boolean reached;
      if (this.continuousMine) {
         LocalDateTime currentTime = this.nowAtDBTz();
         reached = currentTime.isAfter(startTime) && currentTime.isBefore(endTime) || currentTime.isEqual(startTime) || currentTime.isEqual(endTime);
      } else {
         reached = Duration.between(startTime, endTime).toMillis() < this.configBean.logminerWindow * 1000L;
      }

      return reached;
   }

   private void removeProcessedRecords(BufferedTransactionsManager.TransactionInfo records, int sequenceNumber) {
      records.removeProcessedRecords(sequenceNumber);
   }

   private LocalDateTime adjustStartTime(LocalDateTime startTime) {
      return this.useLocalBuffering ? startTime : startTime.minusSeconds(this.configBean.txnWindow);
   }

   private List getLobColumnNames(SchemaAndTable table, Map columns, boolean onlyEmpties) throws OracleCDCUnrecoverableException {
      List lobColumns = new ArrayList();
      if (table != null && columns != null) {
         Map tableSchema = (Map)this.tableSchemas.get(table);
         if (tableSchema == null) {
            return lobColumns;
         } else {
            Iterator var6 = columns.entrySet().iterator();

            while(var6.hasNext()) {
               Map.Entry column = (Map.Entry)var6.next();
               if (!tableSchema.containsKey(column.getKey())) {
                  throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_08, new Object[]{column.getKey(), table}));
               }

               ColumnDescription description = (ColumnDescription)tableSchema.get(column.getKey());
               if (description != null) {
                  int columnType = description.getType();
                  if (columnType == 2004 || columnType == 2005) {
                     if (onlyEmpties) {
                        String columnValue = (String)column.getValue();
                        if (columnValue == null) {
                           continue;
                        }

                        if (columnType == 2004 && columnValue.equals(LobType.BLOB.getEmptyValue()) || columnType == 2005 && columnValue.equals(LobType.CLOB.getEmptyValue())) {
                           lobColumns.add((String)column.getKey());
                        }
                        break;
                     }

                     lobColumns.add((String)column.getKey());
                     break;
                  }
               }
            }

            return lobColumns;
         }
      } else {
         return lobColumns;
      }
   }

   public static String joinColumnNames(Collection columnNames) {
      return StringUtils.join(columnNames, ',');
   }

   public static List splitColumnNames(String columnNames) {
      List result = null;
      if (columnNames != null && !columnNames.isEmpty()) {
         result = Arrays.asList(StringUtils.split(columnNames, ','));
      } else {
         result = new ArrayList();
      }

      return (List)result;
   }

   private Record generateRecord(String sql, Map<String, String> attributes, int operationCode) throws OracleCDCUnrecoverableException {
      SchemaAndTable table = new SchemaAndTable((String)attributes.get("schema"), (String)attributes.get("oracle.cdc.table"));
      int sdcOperationType = ParseUtil.getOperation(operationCode, this.configBean.lobsEnabled);
      String operation = OperationType.getLabelFromIntCode(sdcOperationType);
      attributes.put("sdc.operation.type", String.valueOf(sdcOperationType));
      attributes.put("oracle.cdc.operation", operation);
      String id = this.useLocalBuffering ? (String)attributes.get("oracle.cdc.RS_ID") + "::" + (String)attributes.get("oracle.cdc.SSN") : (String)attributes.get("oracle.cdc.scn") + "::" + (String)attributes.get("SEQ");
      Record record = ((Source.Context)this.getContext()).createRecord(id);
      boolean emptySQL = false;
      if (this.configBean.parseQuery) {
         Map columns = new LinkedHashMap();
         Map whereValues = new LinkedHashMap();
         if (this.configBean.useNewParser) {
            Set columnsExpected = null;
            if (this.configBean.allowNulls && table.isNotEmpty()) {
               columnsExpected = ((Map)this.tableSchemas.get(table)).keySet();
            }

            try {
               TableMetadata tableMetadata = SQLParserUtils.process((SQLParser)this.sqlParser.get(), sql, operationCode, this.configBean.allowNulls, this.configBean.baseConfigBean.caseSensitive, this.configBean.lobsEnabled, columnsExpected);
               columns = tableMetadata.getColumns();
               whereValues = tableMetadata.getWhereValues();
            } catch (UnparseableEmptySQLException var23) {
               LOG.info("Empty Redo Log SQL: '{}'. That is probably caused by a column type not supported by LogMiner.", var23.getMessage(), var23);
               emptySQL = true;
            } catch (UnparseableSQLException var24) {
               throw new OracleCDCUnrecoverableException(var24);
            }
         } else {
            ((SQLListener)this.sqlListener.get()).reset();
            if (this.configBean.baseConfigBean.caseSensitive) {
               ((SQLListener)this.sqlListener.get()).setCaseSensitive();
            }

            if (this.configBean.allowNulls) {
               ((SQLListener)this.sqlListener.get()).allowNulls();
            }

            if (this.configBean.allowNulls && table.isNotEmpty()) {
               ((SQLListener)this.sqlListener.get()).setColumns(((Map)this.tableSchemas.get(table)).keySet());
            }

            if (this.configBean.lobsEnabled) {
               ((SQLListener)this.sqlListener.get()).enableLobs();
            }

            if (StringUtils.isBlank(sql)) {
               LOG.debug("Empty Redo Log SQL: That is probably caused by a column type not supported by LogMiner.");
               emptySQL = true;
            } else {
               try {
                  ((ParseTreeWalker)this.parseTreeWalker.get()).walk((ParseTreeListener)this.sqlListener.get(), ParseUtil.getParserRuleContext(sql, operationCode, this.configBean.lobsEnabled));
               } catch (UnparseableSQLException var22) {
                  throw new OracleCDCUnrecoverableException(var22);
               }

               columns = ((SQLListener)this.sqlListener.get()).getColumns();
               whereValues = ((SQLListener)this.sqlListener.get()).getWhereValues();
            }
         }

         String lobColumnNames;
         if (this.configBean.lobsEnabled && !emptySQL && OracleCDCOperation.isLobOperation(operationCode)) {
            MetaHeader[] var26 = MetaHeader.values();
            int var27 = var26.length;

            for(int var14 = 0; var14 < var27; ++var14) {
               MetaHeader metaHeader = var26[var14];
               lobColumnNames = metaHeader.string();
               String metaValue = (String)((Map)columns).get(lobColumnNames);
               record.getHeader().setAttribute(lobColumnNames, metaValue);
               ((Map)columns).remove(lobColumnNames);
            }
         }

         Map pseudocolumns = SQLParserUtils.filterPseudocolumns((Map)columns);
         Map.Entry pseudocolumn;
         if (this.configBean.putPseudocolumnsInHeader) {
            for(Iterator var29 = pseudocolumns.entrySet().iterator(); var29.hasNext(); ((Map)columns).remove(pseudocolumn.getKey())) {
               pseudocolumn = (Map.Entry)var29.next();
               attributes.put("oracle.cdc.oracle.pseudocolumn." + (String)pseudocolumn.getKey(), (String)pseudocolumn.getValue());
               if (((String)pseudocolumn.getKey()).equalsIgnoreCase(Pseudocolumn.ROWID.getName())) {
                  attributes.put("oracle.cdc.rowId", (String)pseudocolumn.getValue());
               }
            }
         } else {
            String pseudocolumnValue = (String)pseudocolumns.get(Pseudocolumn.ROWID.getName());
            if (pseudocolumnValue != null) {
               attributes.put("oracle.cdc.rowId", pseudocolumnValue);
               ((Map)columns).remove(Pseudocolumn.ROWID.getName());
            } else {
               Iterator var33 = pseudocolumns.entrySet().iterator();

               while(var33.hasNext()) {
                  pseudocolumn = (Map.Entry)var33.next();
                  if (((String)pseudocolumn.getKey()).equalsIgnoreCase(Pseudocolumn.ROWID.getName())) {
                     attributes.put("oracle.cdc.rowId", (String)pseudocolumn.getValue());
                     ((Map)columns).remove(pseudocolumn.getKey());
                     break;
                  }
               }
            }
         }

         Map fields = new HashMap();
         List<UnsupportedFieldTypeException> fieldTypeExceptions = new ArrayList();
         Iterator var37 = ((Map)columns).entrySet().iterator();

         while(var37.hasNext()) {
            Map.Entry column = (Map.Entry)var37.next();
            Field field = this.generateField(table, (String)column.getKey(), (String)column.getValue(), attributes, fieldTypeExceptions);
            if (field != null) {
               fields.put((String)column.getKey(), field);
            }
         }

         switch (OracleCDCOperation.fromOpCode(operationCode)) {
            case INSERT:
               lobColumnNames = joinColumnNames(this.getLobColumnNames(table, (Map)columns, true));
               if (lobColumnNames != null && !lobColumnNames.isEmpty()) {
                  record.getHeader().setAttribute("internal.lobColumns", lobColumnNames);
               }
            case DELETE:
            case SELECT_FOR_UPDATE:
            case LOB_WRITE:
            default:
               break;
            case UPDATE:
               lobColumnNames = joinColumnNames(this.getLobColumnNames(table, (Map)columns, false));
               if (lobColumnNames != null && !lobColumnNames.isEmpty()) {
                  record.getHeader().setAttribute("internal.lobColumns", lobColumnNames);
               }

               this.generatePrimaryKeyValues(table, fields, (Map)whereValues, attributes, fieldTypeExceptions, record);
               break;
            case LOB_TRIM:
               record.getHeader().setAttribute("oracle.cdc.operation.lobColumnName", record.getHeader().getAttribute(MetaHeader.LOB_COLUMN_HEADER.string()));
               record.getHeader().setAttribute("oracle.cdc.operation.lobLength", record.getHeader().getAttribute(MetaHeader.LOB_LENGTH_HEADER.string()));
               record.getHeader().setAttribute("oracle.cdc.operation.lobOperationName", LobOperation.TRIM.getName());
               MetaHeader.removeFromMap((Map)columns);
               MetaHeader.removeFromHeader(record.getHeader());
               break;
            case LOB_ERASE:
               record.getHeader().setAttribute("oracle.cdc.operation.lobColumnName", record.getHeader().getAttribute(MetaHeader.LOB_COLUMN_HEADER.string()));
               record.getHeader().setAttribute("oracle.cdc.operation.lobLength", record.getHeader().getAttribute(MetaHeader.LOB_LENGTH_HEADER.string()));
               record.getHeader().setAttribute("oracle.cdc.operation.lobOffset", record.getHeader().getAttribute(MetaHeader.LOB_OFFSET_HEADER.string()));
               record.getHeader().setAttribute("oracle.cdc.operation.lobOperationName", LobOperation.ERASE.getName());
               MetaHeader.removeFromMap((Map)columns);
               MetaHeader.removeFromHeader(record.getHeader());
         }

         Map sortedFields = this.sortFields(fields, table);
         record.set(Field.create(sortedFields));
         attributes.forEach((k, v) -> {
            record.getHeader().setAttribute(k, v);
         });
         Joiner errorStringJoiner = Joiner.on(", ");
         List errorColumns = Collections.emptyList();
         if (!fieldTypeExceptions.isEmpty()) {
            errorColumns = (List)fieldTypeExceptions.stream().map((ex) -> {
               String fieldTypeName = (String)ParseUtil.JDBCTypeNames.getOrDefault(ex.fieldType, "unknown");
               return "[Column = '" + ex.column + "', Type = '" + fieldTypeName + "', Value = '" + ex.columnVal + "']";
            }).collect(Collectors.toList());
         }

         if (fieldTypeExceptions.isEmpty() && !emptySQL) {
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), ((TableDescription)this.tablePrimaryKeysSpecification.get(table)).getPrimaryKeysJson());
            return record;
         } else {
            String errorString = fieldTypeExceptions.isEmpty() ? "LogMiner returned empty SQL Redo statement." : errorStringJoiner.join(errorColumns);
            boolean add = this.handleUnsupportedFieldTypes(record, errorString, emptySQL);
            if (add) {
               record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), ((TableDescription)this.tablePrimaryKeysSpecification.get(table)).getPrimaryKeysJson());
               return record;
            } else {
               return null;
            }
         }
      } else {
         attributes.forEach((k, v) -> {
            record.getHeader().setAttribute(k, v);
         });
         Map fields = new HashMap();
         fields.put("sql", Field.create(sql));
         record.set(Field.create(fields));
         record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), ((TableDescription)this.tablePrimaryKeysSpecification.get(table)).getPrimaryKeysJson());
         return record;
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

   private Field generateField(SchemaAndTable schemaAndTable, String columnName, String columnValue, Map attributes, List fieldTypeExceptions) throws OracleCDCUnrecoverableException {
      return this.generateField(schemaAndTable, columnName, columnValue, attributes, fieldTypeExceptions, OracleCDCOperation.UNESPECIFIED.getCode());
   }

   private Field generateField(SchemaAndTable schemaAndTable, String columnName, String columnValue, Map attributes, List fieldTypeExceptions, int sourceOpCode) throws OracleCDCUnrecoverableException {
      Field field = null;

      try {
         field = this.objectToField(schemaAndTable, columnName, columnValue, sourceOpCode);
      } catch (UnsupportedFieldTypeException var10) {
         if (LOG.isDebugEnabled()) {
            LOG.debug(String.format("Unsupported field type exception: %s - %s - %s - %s", schemaAndTable.getSchema(), schemaAndTable.getTable(), columnName, columnName), var10);
         }

         if (this.configBean.sendUnsupportedFields) {
            field = Field.create(columnValue);
         }

         fieldTypeExceptions.add(var10);
      }

      if (field != null && this.decimalColumns.containsKey(schemaAndTable) && ((Map)this.decimalColumns.get(schemaAndTable)).containsKey(columnName)) {
         String precision = String.valueOf(((PrecisionAndScale)((Map)this.decimalColumns.get(schemaAndTable)).get(columnName)).precision);
         String scale = String.valueOf(((PrecisionAndScale)((Map)this.decimalColumns.get(schemaAndTable)).get(columnName)).scale);
         attributes.put(CommonDatabaseHeader.COLUMN_PRECISION.get(columnName), precision);
         attributes.put(CommonDatabaseHeader.COLUMN_SCALE.get(columnName), scale);
         field.setAttribute("precision", precision);
         field.setAttribute("scale", scale);
      }

      return field;
   }

   private void generatePrimaryKeyValues(SchemaAndTable schemaAndTable, Map fields, Map whereValues, Map attributes, List fieldTypeExceptions, Record record) throws OracleCDCUnrecoverableException {
      Map primaryKeyBefore = new HashMap();
      Map primaryKeyAfter = new HashMap();
      Iterator var12 = ((Map)this.tableSchemas.get(schemaAndTable)).entrySet().iterator();

      while(var12.hasNext()) {
         Map.Entry dictionaryColumn = (Map.Entry)var12.next();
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
               Field field = this.generateField(schemaAndTable, whereColumnName, whereColumnValue, attributes, fieldTypeExceptions);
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
               record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get((String)dictionaryColumn.getKey()), ((Field)primaryKeyBefore.get(dictionaryColumn.getKey())).getValueAsString());
            }

            if (primaryKeyAfter.containsKey(dictionaryColumn.getKey())) {
               record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get((String)dictionaryColumn.getKey()), ((Field)primaryKeyAfter.get(dictionaryColumn.getKey())).getValueAsString());
            }
         }
      }

   }

   private boolean handleUnsupportedFieldTypes(Record r, String error, boolean emptySQL) throws OracleCDCUnrecoverableException {
      switch (this.configBean.unsupportedFieldOp) {
         case SEND_TO_PIPELINE:
            if (LOG.isDebugEnabled()) {
               LOG.debug(UNSUPPORTED_SEND_TO_PIPELINE, error, r.getHeader().getAttribute("oracle.cdc.table"));
            }

            return !emptySQL;
         case TO_ERROR:
            if (LOG.isDebugEnabled()) {
               LOG.debug(UNSUPPORTED_TO_ERR, error, r.getHeader().getAttribute("oracle.cdc.table"));
            }

            if (!this.errorRecords.offer(new RecordErrorString(r, error))) {
               LOG.error("Record {} with error {} could not be added to error records queue", r, error);
            }

            return false;
         case DISCARD:
            if (LOG.isDebugEnabled()) {
               LOG.debug(UNSUPPORTED_DISCARD, error, r.getHeader().getAttribute("oracle.cdc.table"));
            }

            return false;
         default:
            throw new OracleCDCUnrecoverableException(new IllegalStateException("Unknown Record Handling option"));
      }
   }

   private int addRecordsToQueueOLD(LocalDateTime commitTimestamp, String commitScn, String xid) throws InterruptedException {
      TransactionIdKey key = new TransactionIdKey(xid);
      int seq = 0;
      this.bufferedRecordsLock.lock();

      BufferedTransactionsManager.TransactionInfo records;
      try {
         records = this.bufferedTransactions.getOrDefault(key, EMPTY_LINKED_HASHSET);
         records.completeInserts();
         this.bufferedTransactions.remove(key);
      } finally {
         this.bufferedRecordsLock.unlock();
      }

      ArrayList parseFutures = new ArrayList();
      int sequence = 0;

      while(!records.isEmpty()) {
         RecordSequence r = records.remove();
         if (this.configBean.keepOriginalQuery) {
            r.getHeaders().put("oracle.cdc.query", r.getSqlString());
         }

         r.getHeaders().put("oracle.cdc.sequence.internal", "" + sequence);
         ++sequence;
         Future recordFuture = this.parsingExecutor.submit(() -> {
            return this.generateRecord(r.getSqlString(), r.getHeaders(), r.getOpCode());
         });
         parseFutures.add(new FutureWrapper(recordFuture, r.getSqlString(), r.getSeq()));
      }

      records.close();
      LinkedList recordOffsets = new LinkedList();
      Iterator var28 = parseFutures.iterator();

      String rowId;
      while(var28.hasNext()) {
         FutureWrapper recordFuture = (FutureWrapper)var28.next();

         try {
            Record record = (Record)recordFuture.getFuture().get();
            if (record != null) {
               OracleCDCOffset offset = new OracleCDCOffset();
               offset.setMode("uncommitted").setTimestamp(commitTimestamp).setScn(commitScn).setSequence(recordFuture.getSequence()).setTxnId(xid);
               RecordOffset recordOffset = new RecordOffset(record, offset);
               if (recordOffset.getRecord().getHeader().getAttribute("rollback").equals("1")) {
                  rowId = recordOffset.getRecord().getHeader().getAttribute("oracle.cdc.rowId");
                  Iterator reverseIter = recordOffsets.descendingIterator();

                  while(reverseIter.hasNext()) {
                     if (((RecordOffset)reverseIter.next()).getRecord().getHeader().getAttribute("oracle.cdc.rowId").equals(rowId)) {
                        reverseIter.remove();
                        break;
                     }
                  }
               } else {
                  recordOffsets.add(recordOffset);
               }
            }
         } catch (ExecutionException var26) {
            LOG.error("{}: ", var26.getMessage(), var26);
            Throwable cause = var26.getCause();
            if (cause instanceof UnparseableSQLException) {
               this.unparseable.offer(recordFuture.getSql());
            } else {
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_405, var26, new Object[]{cause}));
               this.otherErrors.offer(new ErrorAndCause(JdbcErrors.JDBC_405, cause));
            }
         }
      }

      var28 = recordOffsets.iterator();

      while(var28.hasNext()) {
         RecordOffset ro = (RecordOffset)var28.next();

         try {
            seq = ro.getOffset().getSequence();

            while(!this.recordQueue.offer(ro, 1L, TimeUnit.SECONDS)) {
               if (((Source.Context)this.getContext()).isStopped()) {
                  return seq;
               }
            }

            LOG.debug("Generated Record: '{}' in transaction Id {}", ro.getRecord(), ro.getRecord().getHeader().getAttribute("oracle.cdc.xid"));
         } catch (InterruptedException var25) {
            InterruptedException ex = var25;

            try {
               String errorMessage = ex.getMessage();
               Throwable cause = ex.getCause();
               rowId = cause != null ? errorMessage + " - " + cause.getMessage() : errorMessage;
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_405, ex, new Object[]{rowId}));
               this.onError(JdbcErrors.JDBC_405, rowId, ex);
            } catch (StageException var22) {
               this.addToStageExceptionsQueue(var22);
            } catch (NullPointerException var23) {
               this.addToStageExceptionsQueue(new StageException(JdbcErrors.JDBC_405, new Object[]{var25, var23}));
            }
         }
      }

      return seq;
   }

   private int addRecordsToQueue(LocalDateTime commitTimestamp, String commitScn, String xid) {
      this.getStageState().getBufferFlushStart().set(LocalDateTime.now());
      this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
      TransactionIdKey key = new TransactionIdKey(xid);
      int seq = 0;
      this.bufferedRecordsLock.lock();

      BufferedTransactionsManager.TransactionInfo records;
      try {
         records = this.bufferedTransactions.getOrDefault(key, EMPTY_LINKED_HASHSET);
         records.completeInserts();
         this.bufferedTransactions.remove(key);
      } finally {
         this.bufferedRecordsLock.unlock();
      }

      FutureAggregator recordAggregator = new FutureAggregator(this.configBean);
      int sequence = 0;
      int aggregatedSequence = 0;
      int recordLimit = 2 * this.configBean.baseConfigBean.maxBatchSize;

      while(!records.isEmpty()) {
         recordAggregator.clear();
         int readRecordCount = 0;
         RecordSequence previousRecord = null;

         while(true) {
            while(readRecordCount < recordLimit && !records.isEmpty()) {
               RecordSequence record = records.remove();
               if (record.getHeaders().get("skip") != null) {
                  LOG.debug("addRecordsToQueue(): skipping record due to 'ROLLBACK TO': {} rowId: '{}'", record.getSqlString(), record.getHeaders().get("oracle.cdc.rowId"));
                  ++readRecordCount;
                  previousRecord = null;
               } else {
                  if (!OracleCDCOperation.isGroupable(record.getOpCode())) {
                     ++readRecordCount;
                  }

                  if (previousRecord != null && OracleCDCOperation.isGroupable(previousRecord.getOpCode()) && (OracleCDCOperation.nextGroupItem(previousRecord.getOpCode()).getCode() != record.getOpCode() || previousRecord.getRowId() == null || !previousRecord.getRowId().equals(record.getRowId()))) {
                     ++readRecordCount;
                  }

                  previousRecord = record;
                  if (this.configBean.keepOriginalQuery) {
                     record.getHeaders().put("oracle.cdc.query", record.getSqlString());
                  }

                  record.getHeaders().put("oracle.cdc.sequence.internal", "" + sequence);
                  ++sequence;

                  try {
                     Future recordFuture = this.parsingExecutor.submit(() -> {
                        return this.generateRecord(record.getSqlString(), record.getHeaders(), record.getOpCode());
                     });
                     recordAggregator.add(new FutureWrapper(recordFuture, record.getSqlString(), record.getSeq(), record.getOpCode()));
                  } catch (Exception var27) {
                     LOG.error("Exception preparing parser tasks {}", var27.getMessage(), var27);
                     Throwable cause = var27.getCause();
                     this.otherErrors.offer(new ErrorAndCause(JdbcErrors.JDBC_405, (Throwable)(cause != null ? cause : var27)));
                  }
               }
            }

            Iterator var29 = recordAggregator.iterator();

            while(var29.hasNext()) {
               FutureItem recordFuture = (FutureItem)var29.next();
               Queue issues = recordAggregator.issues();

               try {
                  this.throwNextIssue(issues);
                  Record record = recordFuture.getRecord();
                  if (record != null) {
                     record.getHeader().setAttribute("oracle.cdc.sequence.internal", "" + aggregatedSequence);
                     ++aggregatedSequence;
                     OracleCDCOffset offset = new OracleCDCOffset();
                     offset.setMode("uncommitted").setTimestamp(commitTimestamp).setScn(commitScn).setSequence(recordFuture.getSequence()).setTxnId(xid);
                     RecordOffset recordOffset = new RecordOffset(record, offset);
                     seq = recordOffset.getOffset().getSequence();

                     while(!this.recordQueue.offer(recordOffset, 1L, TimeUnit.SECONDS)) {
                        if (((Source.Context)this.getContext()).isStopped()) {
                           records.close();
                           return seq;
                        }
                     }

                     if (LOG.isTraceEnabled()) {
                        LOG.trace("Generated Record: '{}' in transaction Id {}", recordOffset.getRecord(), recordOffset.getRecord().getHeader().getAttribute("oracle.cdc.xid"));
                     }
                  }
               } catch (ExecutionException | IOException | NullPointerException | ParsingTimeoutException | UnexpectedException | InterruptedException var28) {
                  Exception exception = var28;
                  String errorSql = recordFuture != null ? (recordFuture.getSql() != null ? recordFuture.getSql() : "Empty") : "Unknown";
                  LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_405, var28, new Object[]{errorSql}));

                  try {
                     this.onError(JdbcErrors.JDBC_405, exception);
                  } catch (StageException var25) {
                     this.addToStageExceptionsQueue(var25);
                  } catch (NullPointerException var26) {
                     this.addToStageExceptionsQueue(new StageException(JdbcErrors.JDBC_405, new Object[]{var28, var26}));
                  }
               }
            }

            this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
            break;
         }
      }

      records.close();
      this.getStageState().getBufferFlushStart().set(null);
      this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
      return seq;
   }

   private void throwNextIssue(Queue issues) throws InterruptedException, ExecutionException, IOException, ParsingTimeoutException, UnexpectedException {
      Exception issue = (Exception)issues.poll();
      if (issue != null) {
         if (issue instanceof InterruptedException) {
            throw (InterruptedException)issue;
         } else if (issue instanceof ExecutionException) {
            throw (ExecutionException)issue;
         } else if (issue instanceof IOException) {
            throw (IOException)issue;
         } else if (issue instanceof ParsingTimeoutException) {
            throw (ParsingTimeoutException)issue;
         } else {
            throw new UnexpectedException(Utils.format("Unexpected exception: {}", new Object[]{issue.getMessage()}), issue);
         }
      }
   }

   private EventRecord createEventRecord(DDL_EVENT type, String redoSQL, SchemaAndTable schemaAndTable, String scnSeq, boolean sendSchema, String timestamp) {
      EventRecord event = ((Source.Context)this.getContext()).createEventRecord(type.name(), 1, scnSeq);
      event.getHeader().setAttribute("oracle.cdc.table", schemaAndTable.getTable());
      if (redoSQL != null) {
         event.getHeader().setAttribute("oracle.cdc.ddl", redoSQL);
      }

      if (timestamp != null) {
         event.getHeader().setAttribute("oracle.cdc.timestamp", timestamp);
      }

      Map fields = new HashMap();
      if (sendSchema) {
         Map schema = (Map)this.tableSchemas.get(schemaAndTable);
         Iterator var10 = schema.entrySet().iterator();

         while(var10.hasNext()) {
            Map.Entry column = (Map.Entry)var10.next();
            fields.put((String)column.getKey(), Field.create((String)ParseUtil.JDBCTypeNames.get(((ColumnDescription)column.getValue()).getType())));
         }
      }

      event.set(Field.create(fields));
      LOG.debug(String.format("Event produced: %s", event));
      return event;
   }

   private DDL_EVENT getDdlType(String redoSQL) {
      DDL_EVENT ddlType;
      try {
         Matcher ddlMatcher = this.ddlPattern.matcher(redoSQL.toUpperCase());
         if (!ddlMatcher.find()) {
            ddlType = OracleCDCSource.DDL_EVENT.UNKNOWN;
         } else {
            ddlType = OracleCDCSource.DDL_EVENT.valueOf(ddlMatcher.group(1));
         }
      } catch (IllegalArgumentException var4) {
         LOG.warn("Unknown DDL Type for statement: " + redoSQL, var4);
         ddlType = OracleCDCSource.DDL_EVENT.UNKNOWN;
      }

      return ddlType;
   }

   private boolean validateWithNameFilters(SchemaAndTable schemaAndTable) {
      return this.tableFilters.stream().anyMatch((filter) -> {
         return filter.getSchemaPattern().matcher(schemaAndTable.getSchema()).matches() && filter.getTablePattern().matcher(schemaAndTable.getTable()).matches() && (filter.getExclusionPattern() == null || !filter.getExclusionPattern().matcher(schemaAndTable.getTable()).matches());
      });
   }

   private boolean refreshCachedSchema(BigDecimal scnDecimal, SchemaAndTable schemaAndTable) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      try {
         if (!this.tableSchemaLastUpdate.containsKey(schemaAndTable) || scnDecimal.compareTo((BigDecimal)this.tableSchemaLastUpdate.get(schemaAndTable)) > 0) {
            if (this.containerized) {
               this.getDdlConnection();
               this.ddlConnectionBodyguard.switchSessionToPluggable();
            }

            TableDescription tableDescription = this.getTableSchema(schemaAndTable, ConnectionBodyguard.SessionMode.DDL);
            this.tableSchemas.put(schemaAndTable, tableDescription.getColumns());
            this.tablePrimaryKeysSpecification.put(schemaAndTable, tableDescription);
            this.tableSchemaLastUpdate.put(schemaAndTable, scnDecimal);
            boolean var4 = true;
            return var4;
         }
      } catch (OracleCDCUnrecoverableException var8) {
         if (!(var8.getCause() instanceof SQLException) || ((SQLException)var8.getCause()).getErrorCode() != OracleErrorMessage.ORA_00942.getCode()) {
            throw new OracleCDCRecoverableException(var8);
         }

         LOG.debug("Ignoring non existent table error on table: {}", schemaAndTable);
      } finally {
         this.getDdlConnection();
         this.ddlConnectionBodyguard.configureSession();
      }

      return false;
   }

   private boolean removeCachedSchema(SchemaAndTable schemaAndTable) {
      this.tableSchemaLastUpdate.remove(schemaAndTable);
      return this.tableSchemas.remove(schemaAndTable) != null;
   }

   private LocalDateTimeWindow getEndTimeForStartTime(LocalDateTime startTime) throws OracleCDCUnrecoverableException {
      LocalDateTime dbTime = this.nowAtDBTz();
      DayLightSavingTimeAssistant dayLightSavingTimeAgent = new DayLightSavingTimeAssistant(this.zoneId);
      DayLightSavingTimeAnalysis dayLightSavingTimeAnalysis = dayLightSavingTimeAgent.checkCriticalInstant(dbTime);
      if (dayLightSavingTimeAnalysis.isCriticalInstant()) {
         try {
            this.haltMining((int)(dayLightSavingTimeAnalysis.getHaltTime() / 1000L), HaltBaseline.SERVER);
         } finally {
            dbTime = this.nowAtDBTz();
         }
      }

      LocalDateTime endTime = startTime.plusSeconds(this.configBean.logminerWindow);
      if (!this.continuousMine) {
         endTime = gap(new OracleCDCWindow(startTime, endTime), dbTime, this.configBean.minimumOperationDistance, true).end;
      }

      dayLightSavingTimeAnalysis = dayLightSavingTimeAgent.checkCriticalWindow(startTime, endTime);
      if (dayLightSavingTimeAnalysis.isCriticalWindow()) {
         startTime = dayLightSavingTimeAnalysis.getWrapperTimeWindow().getLeft();
         endTime = dayLightSavingTimeAnalysis.getWrapperTimeWindow().getRight();
         if (!this.continuousMine && endTime.isAfter(dbTime)) {
            this.haltMining((int)ChronoUnit.SECONDS.between(dbTime, endTime), HaltBaseline.DATABASE);
         }
      }

      return new LocalDateTimeWindow(startTime, endTime);
   }

   @VisibleForTesting
   public static OracleCDCWindow gap(OracleCDCWindow window, LocalDateTime now, int gap, boolean wait) {
      LocalDateTime edge = now.minusSeconds((long)gap + 1L);
      if (window.start.isBefore(edge)) {
         if (window.end.isBefore(edge)) {
            window.sleep = 0L;
         } else {
            window.sleep = 0L;
            window.end = edge.minusSeconds(1L);
         }
      } else if (window.start.isEqual(edge)) {
         window.sleep = 1L;
         window.end = edge;
      } else {
         window.sleep = Duration.between(now, window.start.plusSeconds((long)gap + 1L + 1L)).toMillis() / 1000L;
         window.end = window.start;
      }

      if (window.sleep > 0L) {
         LOG.debug("Waiting {} seconds to create a new LogMiner session as end time is after boundary lag - Start Time: '{}' - End Time: '{}' - Edge Time: '{}' - Database Time: {}", new Object[]{window.sleep, window.start, window.end, edge, now});
         if (wait) {
            try {
               TimeUnit.SECONDS.sleep(window.sleep + 1L);
            } catch (InterruptedException var6) {
               Thread.currentThread().interrupt();
            }
         }
      } else {
         LOG.debug("No need to wait to create a new LogMiner session - Start Time: '{}' - End Time: '{}' - Edge Time: '{}' - Database Time: {}", new Object[]{window.start, window.end, edge, now});
      }

      return window;
   }

   private void haltMining(int pauseSeconds, HaltBaseline haltBaseline) throws OracleCDCUnrecoverableException {
      try {
         this.getStageState().getWindowMiningState().set(OracleCDCSourceMiningState.PAUSED);
         this.getStageState().getWindowRemainingPauseTime().set((long)pauseSeconds);
         this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
         int remainingSeconds = pauseSeconds;
         LocalDateTime resumeDateTime = this.generateNow(haltBaseline).plusSeconds((long)pauseSeconds);

         while(this.generateNow(haltBaseline).isBefore(resumeDateTime)) {
            this.sleepCurrentThread(Math.min(remainingSeconds, 30000));
            remainingSeconds = (int)ChronoUnit.SECONDS.between(this.generateNow(haltBaseline), resumeDateTime);
            remainingSeconds = Math.max(remainingSeconds, 0);
            this.getStageState().getWindowRemainingPauseTime().set((long)remainingSeconds);
            this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
         }
      } finally {
         this.getStageState().getWindowMiningState().set(OracleCDCSourceMiningState.ACTIVE);
         this.getStageMetrics().populateGauges(this.getContext(), this.logMinerSession, this.getStageState());
      }

   }

   private LocalDateTime generateNow(HaltBaseline haltBaseline) throws OracleCDCUnrecoverableException {
      return haltBaseline == HaltBaseline.SERVER ? LocalDateTime.now() : this.nowAtDBTz();
   }

   private Map mappingParameters() {
      Map parameters = new HashMap();
      parameters.put("zoneId", this.zoneId);
      return parameters;
   }

   private void initializeTableFilters(List issues) {
      Pattern schemaPattern;
      Pattern tablePattern;
      Pattern exclusionPattern;
      for(Iterator var2 = this.configBean.baseConfigBean.schemaTableConfigs.iterator(); var2.hasNext(); this.tableFilters.add(new TableFilter(schemaPattern, tablePattern, exclusionPattern))) {
         SchemaTableConfigBean tables = (SchemaTableConfigBean)var2.next();
         schemaPattern = null;
         tablePattern = null;
         exclusionPattern = null;

         String errorInformation;
         try {
            schemaPattern = this.createRegexFromSqlLikePattern(tables.schema);
         } catch (Exception var11) {
            errorInformation = var11.getMessage();
            LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_12, var11, new Object[]{tables.schema, errorInformation}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs.schema", OracleErrors.ORACLE_CDC_CLIENT_INIT_12, new Object[]{tables.schema, errorInformation}));
         }

         try {
            tablePattern = this.createRegexFromSqlLikePattern(tables.table);
         } catch (Exception var10) {
            errorInformation = var10.getMessage();
            LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_13, var10, new Object[]{tables.table, errorInformation}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs.schema", OracleErrors.ORACLE_CDC_CLIENT_INIT_13, new Object[]{tables.table, errorInformation}));
         }

         try {
            exclusionPattern = StringUtils.isEmpty(tables.excludePattern) ? null : Pattern.compile(tables.excludePattern);
         } catch (Exception var9) {
            errorInformation = var9.getMessage();
            LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_51, var9, new Object[]{tables.excludePattern, errorInformation}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CDC.name(), "oracleCDCConfigBean.baseConfigBean.schemaTableConfigs.schema", JdbcInitErrors.JDBC_INIT_51, new Object[]{tables.excludePattern, errorInformation}));
         }
      }

   }

   private void initializeTableSchemasCache(int databaseVersion, List issues) {
      if (databaseVersion >= 12 && !StringUtils.isEmpty(this.configBean.pdb)) {
         try {
            this.dmlConnectionBodyguard.switchSessionToPluggable();
         } catch (OracleCDCRecoverableException var14) {
            LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_15, var14, new Object[]{this.configBean.pdb, var14.getMessage()}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "hikariConfigBean.connection.username", OracleErrors.ORACLE_CDC_CLIENT_INIT_15, new Object[]{this.configBean.pdb, var14.getMessage()}));
            return;
         }

         this.containerized = true;
      }

      BigDecimal lastSCN;
      try {
         lastSCN = this.getEndingSCN();
      } catch (OracleCDCUnrecoverableException var13) {
         LOG.error("Could not retrieve the last SCN from database", var13);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "hikariConfigBean.connection.username", OracleErrors.ORACLE_CDC_CLIENT_INIT_16, new Object[]{var13.getMessage()}));
         return;
      }

      Iterator var4 = this.configBean.baseConfigBean.schemaTableConfigs.iterator();

      while(var4.hasNext()) {
         SchemaTableConfigBean tables = (SchemaTableConfigBean)var4.next();
         Pattern exclusionPattern = Pattern.compile(tables.excludePattern);

         String schemaName;
         try {
            ResultSet rs = this.jdbcUtil.getTableAndViewMetadata(this.getDmlConnection(), tables.schema, tables.table);

            label100:
            while(true) {
               try {
                  String tableName;
                  do {
                     if (!rs.next()) {
                        break label100;
                     }

                     schemaName = rs.getString("TABLE_SCHEM");
                     tableName = rs.getString("TABLE_NAME");
                  } while(tables.excludePattern != null && exclusionPattern.matcher(tableName).matches());

                  SchemaAndTable table = new SchemaAndTable(schemaName.trim(), tableName.trim());

                  try {
                     TableDescription tableDescription = this.getTableSchema(table, ConnectionBodyguard.SessionMode.DML);
                     this.tableSchemas.put(table, tableDescription.getColumns());
                     this.tablePrimaryKeysSpecification.put(table, tableDescription);
                     if (lastSCN != null) {
                        this.tableSchemaLastUpdate.put(table, lastSCN);
                     }
                     continue;
                  } catch (OracleCDCUnrecoverableException var16) {
                     LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_17, var16, new Object[]{table, var16.getMessage()}));
                     issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "hikariConfigBean.connection.username", OracleErrors.ORACLE_CDC_CLIENT_INIT_17, new Object[]{table, var16.getMessage()}));
                  }
               } catch (Throwable var17) {
                  if (rs != null) {
                     try {
                        rs.close();
                     } catch (Throwable var12) {
                        var17.addSuppressed(var12);
                     }
                  }

                  throw var17;
               }

               if (rs != null) {
                  rs.close();
               }

               return;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (OracleCDCUnrecoverableException | SQLException var18) {
            schemaName = ErrorInformationRetriever.retrieveErrorCause(var18);
            LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_18, var18, new Object[]{tables.schema, tables.table, schemaName}));
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", OracleErrors.ORACLE_CDC_CLIENT_INIT_18, new Object[]{tables.schema, tables.table, schemaName}));
            return;
         }
      }

      if (issues.isEmpty()) {
         if (this.containerized) {
            try {
               this.dmlConnectionBodyguard.switchSessionToRoot();
               LOG.info("Switched to CDB$ROOT to start LogMiner.");
            } catch (OracleCDCRecoverableException var15) {
               String errorInfo = var15.getCause() != null ? var15.getMessage() + " - " + var15.getCause().getMessage() : var15.getMessage();
               LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_19, var15, new Object[]{errorInfo}));
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "hikariConfigBean.connection.username", OracleErrors.ORACLE_CDC_CLIENT_INIT_19, new Object[]{errorInfo}));
            }
         }

      }
   }

   @VisibleForTesting
   Pattern createRegexFromSqlLikePattern(String pattern) throws OracleCDCUnrecoverableException {
      if (forbiddenSlashPattern.matcher(pattern).find()) {
         LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_20, new Object[]{pattern}));
         throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_INIT_20, new Object[]{pattern}));
      } else if (pattern.endsWith(LIKE_ESCAPE_STRING)) {
         LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_INIT_21, new Object[]{pattern}));
         throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_INIT_21, new Object[]{pattern}));
      } else {
         StringBuilder regex = new StringBuilder();
         StringBuilder token = new StringBuilder();

         for(int i = 0; i < pattern.length(); ++i) {
            char c = pattern.charAt(i);
            if (c == '/') {
               ++i;
               token.append(pattern.charAt(i));
            } else if (c != '%' && c != '_') {
               token.append(c);
            } else {
               if (token.length() > 0) {
                  regex.append("\\Q").append(token).append("\\E");
                  token.setLength(0);
               }

               if (c == '%') {
                  regex.append(".*");
               } else {
                  regex.append('.');
               }
            }
         }

         if (token.length() > 0) {
            regex.append("\\Q").append(token).append("\\E");
         }

         return Pattern.compile(regex.toString());
      }
   }

   @VisibleForTesting
   public @NotNull LocalDateTime nowAtDBTz() throws OracleCDCUnrecoverableException {
      try {
         PreparedStatement query = this.getDmlConnection().prepareStatement(GET_SYSTIMESTAMP);

         LocalDateTime var3;
         try {
            query.setMaxRows(1);
            ResultSet rs = query.executeQuery();

            try {
               if (!rs.next()) {
                  throw new SQLException("Missing current Date");
               }

               var3 = OracleCDCHelper.toLocalDateTime(rs.getString(1));
            } catch (Throwable var7) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var8) {
            if (query != null) {
               try {
                  query.close();
               } catch (Throwable var5) {
                  var8.addSuppressed(var5);
               }
            }

            throw var8;
         }

         if (query != null) {
            query.close();
         }

         return var3;
      } catch (SQLException var9) {
         throw new OracleCDCUnrecoverableException(OracleErrors.ORACLE_CDC_CLIENT_00.getMessage(), var9);
      }
   }

   private BigDecimal getEndingSCN() throws OracleCDCUnrecoverableException {
      try {
         PreparedStatement getLatestSCN = this.getDmlConnection().prepareStatement("SELECT CURRENT_SCN FROM GV$DATABASE");

         BigDecimal var4;
         try {
            ResultSet rs = getLatestSCN.executeQuery();

            try {
               if (!rs.next()) {
                  throw new SQLException("Missing current SCN");
               }

               BigDecimal scn = rs.getBigDecimal(1);
               if (LOG.isDebugEnabled()) {
                  LOG.debug("Current latest SCN is: {}", scn.toPlainString());
               }

               var4 = scn;
            } catch (Throwable var7) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var8) {
            if (getLatestSCN != null) {
               try {
                  getLatestSCN.close();
               } catch (Throwable var5) {
                  var8.addSuppressed(var5);
               }
            }

            throw var8;
         }

         if (getLatestSCN != null) {
            getLatestSCN.close();
         }

         return var4;
      } catch (SQLException var9) {
         LOG.error("Error while getting current SCN.", var9);
         throw new OracleCDCUnrecoverableException(var9);
      }
   }

   private TableDescription getTableSchema(SchemaAndTable schemaAndTable, ConnectionBodyguard.SessionMode mode) throws OracleCDCUnrecoverableException {
      Map columns = new LinkedHashMap();
      Map primaryKeyColumns = new LinkedHashMap();
      Connection connection = mode == ConnectionBodyguard.SessionMode.DDL ? this.getDdlConnection() : this.getDmlConnection();
      String query = "SELECT * FROM \"" + schemaAndTable.getSchema() + "\".\"" + schemaAndTable.getTable() + "\" WHERE 1 = 0";

      try {
         Statement schemaStatement = connection.createStatement();

         try {
            ResultSet rs = schemaStatement.executeQuery(query);

            try {
               ResultSetMetaData md = rs.getMetaData();
               int colCount = md.getColumnCount();

               for(int i = 1; i <= colCount; ++i) {
                  int colType = md.getColumnType(i);
                  String colName = md.getColumnName(i);
                  if (!this.configBean.baseConfigBean.caseSensitive) {
                     colName = colName.toUpperCase();
                  }

                  if (colType == 91 || colType == 92 || colType == 93) {
                     this.dateTimeColumns.computeIfAbsent(schemaAndTable, (k) -> {
                        return new HashMap();
                     });
                     ((Map)this.dateTimeColumns.get(schemaAndTable)).put(colName, md.getColumnTypeName(i));
                  }

                  if (colType == 3 || colType == 2) {
                     this.decimalColumns.computeIfAbsent(schemaAndTable, (k) -> {
                        return new HashMap();
                     });
                     ((Map)this.decimalColumns.get(schemaAndTable)).put(colName, new PrecisionAndScale(md.getPrecision(i), md.getScale(i)));
                  }

                  columns.put(colName, new ColumnDescription(md.getColumnType(i)));
                  primaryKeyColumns.put(colName, new ExtendedColumnDescription(md.getColumnType(i), md.getColumnDisplaySize(i), md.getPrecision(i), md.getScale(i), md.isSigned(i), md.isCurrency(i)));
               }
            } catch (Throwable var17) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var15) {
                     var17.addSuppressed(var15);
                  }
               }

               throw var17;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var18) {
            if (schemaStatement != null) {
               try {
                  schemaStatement.close();
               } catch (Throwable var14) {
                  var18.addSuppressed(var14);
               }
            }

            throw var18;
         }

         if (schemaStatement != null) {
            schemaStatement.close();
         }
      } catch (SQLException var19) {
         throw new OracleCDCUnrecoverableException(var19);
      }

      this.annotatePrimaryKeys(schemaAndTable.getSchema(), schemaAndTable.getTable(), columns, primaryKeyColumns);

      try {
         return (new TableDescription(columns, primaryKeyColumns)).serialize();
      } catch (IOException var16) {
         throw new OracleCDCUnrecoverableException(var16);
      }
   }

   private void annotatePrimaryKeys(String schema, String table, Map columns, Map<String, String> primaryKeyColumns) throws OracleCDCUnrecoverableException {
      try {
         List<String> primaryKeys = this.jdbcUtil.getPrimaryKeys(this.getDmlConnection(), schema, table);
         if (!this.configBean.baseConfigBean.caseSensitive) {
            primaryKeys.replaceAll(String::toUpperCase);
            primaryKeyColumns.entrySet().removeIf((e) -> {
               return !primaryKeys.contains(e.getKey());
            });
         }

         Iterator var6 = primaryKeys.iterator();

         while(var6.hasNext()) {
            String primaryKey = (String)var6.next();
            if (!columns.containsKey(primaryKey)) {
               throw new OracleCDCUnrecoverableException(new StageException(JdbcErrors.JDBC_625, new Object[]{schema, table, primaryKey}));
            }

            ((ColumnDescription)columns.get(primaryKey)).setPrimaryKey(true);
         }

      } catch (StageException var8) {
         throw new OracleCDCUnrecoverableException(var8);
      }
   }

   private int getDBVersion(List issues) {
      try {
         Statement statement = this.getDmlConnection().createStatement();

         label75: {
            int var6;
            try {
               ResultSet versionSet;
               label77: {
                  versionSet = statement.executeQuery("SELECT version FROM product_component_version");

                  try {
                     if (versionSet.next()) {
                        String versionStr = versionSet.getString("version");
                        if (versionStr != null) {
                           int majorVersion = Integer.parseInt(versionStr.substring(0, versionStr.indexOf(46)));
                           LOG.info("Oracle version is {}", majorVersion);
                           var6 = majorVersion;
                           break label77;
                        }
                     }
                  } catch (Throwable var9) {
                     if (versionSet != null) {
                        try {
                           versionSet.close();
                        } catch (Throwable var8) {
                           var9.addSuppressed(var8);
                        }
                     }

                     throw var9;
                  }

                  if (versionSet != null) {
                     versionSet.close();
                  }
                  break label75;
               }

               if (versionSet != null) {
                  versionSet.close();
               }
            } catch (Throwable var10) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var7) {
                     var10.addSuppressed(var7);
                  }
               }

               throw var10;
            }

            if (statement != null) {
               statement.close();
            }

            return var6;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (OracleCDCUnrecoverableException | SQLException var11) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_INIT_22, var11, new Object[]{var11.getMessage()}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", OracleErrors.ORACLE_CDC_CLIENT_INIT_22, new Object[]{var11.getMessage()}));
      }

      return -1;
   }

   public void destroy() {
      LOG.debug("Stopping LogMiner worker...");
      this.getLogMinerWorkerState().setShutdownRequested(true);
      if (this.getLogMinerWorkerState().isFlushing()) {
         LOG.debug("Waiting for LogMiner worker to flush pending operations...");
         long startWaitTime = System.currentTimeMillis();

         while(this.getLogMinerWorkerState().isFlushing() && System.currentTimeMillis() < startWaitTime + 300000L) {
            this.sleepCurrentThread(1000);
         }

         LOG.debug("LogMiner worker is going to be destroyed after given some time to flush...");
      } else if (this.getLogMinerWorkerState().getLastFetchTime() == -1L) {
         LOG.debug("LogMiner worker didn't fetch any records yet. Doing direct shutdown...");
      } else if (System.currentTimeMillis() > this.getLogMinerWorkerState().getLastFetchTime() + 15000L) {
         LOG.debug("LogMiner worker didn't fetch records during the last 15000 milliseconds. Doing direct shutdown...");
      } else {
         LOG.debug("Waiting 15000 milliseconds before forcing LogMiner worker shutdown");
         this.sleepCurrentThread(15000);
         LOG.debug("LogMiner worker is going to be destroyed...");
      }

      try {
         if (this.getLogMinerWorkerState().getResultSet() != null) {
            this.getLogMinerWorkerState().getResultSet().cancel();
         }
      } catch (SQLException var15) {
         LOG.warn("Unexpected error cancelling LogMiner worker running result set", var15);
      }

      try {
         if (this.logMinerSession != null && this.logMinerSession.getQueryContentStatement() != null) {
            this.logMinerSession.getQueryContentStatement().cancel();
         }
      } catch (SQLException var14) {
         LOG.warn("Unexpected error cancelling LogMiner worker running statement", var14);
      }

      this.generationExecutor.shutdownNow();
      LOG.debug("LogMiner worker stopped");

      try {
         if (this.logMinerSession != null) {
            this.logMinerSession.close();
         }
      } catch (OracleCDCRecoverableException var13) {
         LOG.warn("Error while stopping LogMiner session", var13);
      }

      try {
         this.closeAllStatements();
      } catch (Exception var12) {
         LOG.warn("Error while attempting to close all statements", var12);
      }

      this.ddlConnectionBodyguard.destroySession();
      this.dmlConnectionBodyguard.destroySession();
      this.bufferedRecordsLock.lock();

      try {
         this.bufferedTransactions.closeAll();
      } finally {
         this.bufferedRecordsLock.unlock();
      }

      this.getLogMinerWorkerState().setGenerationStarted(false);
      if (this.parsingExecutor != null) {
         this.parsingExecutor.shutdownNow();
      }

      if (this.txnBufferLocation != null && this.txnBufferLocation.exists()) {
         try {
            FileUtils.deleteDirectory(this.txnBufferLocation);
            LOG.debug("Deleted directory \"{}\"", this.txnBufferLocation.getAbsoluteFile());
         } catch (IOException var10) {
            LOG.error("Unexpected error deleting directory \"{}\"", this.txnBufferLocation.getAbsoluteFile(), var10);
         }
      }

   }

   private void closeAllStatements() throws Exception {
      java.lang.reflect.Field[] fields = this.getClass().getDeclaredFields();
      Method method = Statement.class.getMethod("close");
      java.lang.reflect.Field[] var3 = fields;
      int var4 = fields.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         java.lang.reflect.Field field = var3[var5];
         if (Statement.class.isAssignableFrom(field.getClass())) {
            field.setAccessible(true);

            try {
               method.invoke(field.get(this));
            } catch (Exception var8) {
               LOG.warn("Error while closing statement " + field.getName(), var8);
            }
         }
      }

   }

   private Field objectToField(SchemaAndTable schemaAndTable, String column, String columnValue, int sourceOpCode) throws OracleCDCUnrecoverableException {
      Map tableSchema = (Map)this.tableSchemas.get(schemaAndTable);
      if (!tableSchema.containsKey(column)) {
         throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_08, new Object[]{column, schemaAndTable}));
      } else {
         int columnType = ((ColumnDescription)tableSchema.get(column)).getType();
         int maxLobSize = sourceOpCode == OracleCDCOperation.LOB_WRITE.getCode() ? 0 : this.configBean.maxLobSize;

         try {
            return ParseUtil.generateFieldForSource(this.logMinerSession.isEmptyStringEqualsNull(), column, columnValue, columnType, this.dateTimeColumnHandler, new ParseUtilParameters(this.configBean.lobsEnabled, maxLobSize, true));
         } catch (StageException var9) {
            throw new OracleCDCUnrecoverableException(var9);
         }
      }
   }

   private void discardOldUncommitted(LocalDateTime startTime) {
      if (this.useLocalBuffering) {
         this.bufferedRecordsLock.lock();

         try {
            AtomicInteger txnDiscarded = new AtomicInteger(0);
            AtomicInteger recordsDiscarded = new AtomicInteger(0);
            LOG.info("Removing expired transactions.");
            List expired = this.bufferedTransactions.expired(startTime, this.recoveryOffset, this.initialOffset, this.configBean.txnWindow, this.configBean.logminerWindow);

            TransactionIdKey key;
            for(Iterator var8 = expired.iterator(); var8.hasNext(); this.bufferedTransactions.remove(key)) {
               key = (TransactionIdKey)var8.next();
               BufferedTransactionsManager.TransactionInfo transaction = this.bufferedTransactions.get(key);
               LOG.info(String.format("Removing transaction with id: %s", key.getTxnId()));
               if (!this.configBean.discardExpired) {
                  for(Iterator iterator = transaction.iterator(); iterator.hasNext(); recordsDiscarded.incrementAndGet()) {
                     RecordSequence x = (RecordSequence)iterator.next();

                     try {
                        Record record = this.generateRecord(x.getSqlString(), x.getHeaders(), x.getOpCode());
                        if (record != null) {
                           this.expiredRecords.offer(new RecordTxnInfo(record, key.getTxnId(), key.getTxnStartTime()));
                        }
                     } catch (OracleCDCUnrecoverableException var15) {
                        if (var15.getCause() instanceof UnparseableSQLException) {
                           this.unparseable.offer(x.getSqlString());
                        } else {
                           LOG.warn(String.format("Managed error while generating expired record from SQL: %s", x.getSqlString()));
                        }
                     } catch (Exception var16) {
                        LOG.warn(String.format("Unmanaged error while generating expired record from SQL: %s", x.getSqlString()));
                     }
                  }
               }

               txnDiscarded.incrementAndGet();
               if (transaction != null) {
                  transaction.completeInserts();
                  transaction.close();
               }
            }

            this.getStageState().getOperationsDiscardedExpired().addAndGet((long)recordsDiscarded.get());
            this.getStageState().getTransactionsDiscardedExpired().addAndGet((long)txnDiscarded.get());
            LOG.info(Utils.format("Removed {} transactions and a total of {} records.", new Object[]{txnDiscarded.get(), recordsDiscarded.get()}));
         } finally {
            this.bufferedRecordsLock.unlock();
         }

      }
   }

   public OracleCDCSourceState getStageState() {
      return this.stageState;
   }

   public void setStageState(OracleCDCSourceState stageState) {
      this.stageState = stageState;
   }

   public LogMinerWorkerState getLogMinerWorkerState() {
      return this.logMinerWorkerState;
   }

   public OracleCDCSourceMetrics getStageMetrics() {
      return this.stageMetrics;
   }

   public void setStageMetrics(OracleCDCSourceMetrics stageMetrics) {
      this.stageMetrics = stageMetrics;
   }

   public void createLogMinerSession() throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      this.logMinerSession = (new LogMinerSession.Builder(this.dmlConnectionBodyguard, this.getContext(), this.getLogMinerWorkerState(), this.databaseVersion, this.dmlConnectionBodyguard.getContainer(), this.zoneId)).setQueryTimeout(this.configBean.baseConfigBean.queryTimeout).setWindowWaitTime(this.configBean.windowWaitTime).setWindowWarmupTime(this.configBean.windowWarmupTime).setContinuousMine(this.continuousMine).setScanUnsupportedOperations(this.configBean.scanUnsupportedOperations).enableLobs(this.configBean.lobsEnabled).setDictionarySource(this.configBean.dictionary).setDDLDictTracking(this.shouldTrackDDL).setCommittedDataOnly(!this.useLocalBuffering).setTablesForMining(this.configBean.baseConfigBean.schemaTableConfigs).setTrackedOperations(this.configBean.baseConfigBean.changeTypes).setStageState(this.getStageState()).build();
   }

   private void recoverLogMinerSession() throws OracleCDCUnrecoverableException {
      OracleCDCConstants.RetryPolicy policy = OracleCDCConstants.RetryPolicy.RECOVER_LOGMINER_SESSION;
      int iteration = 0;

      while(true) {
         if ((long)iteration < policy.getBackoffRetries() && !((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
            if (iteration > 0) {
               long sleepTime = policy.time((long)iteration);

               try {
                  LOG.debug("Recovering LogMiner session... Waiting {} milliseconds before retry {} out of {}", new Object[]{sleepTime, iteration, policy.getBackoffRetries() - 1L});
                  Thread.sleep(sleepTime);
               } catch (InterruptedException var6) {
                  Thread.currentThread().interrupt();
               }
            }

            if (!((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
               try {
                  LOG.debug("Recovering LogMiner session... Try {} out of {}", iteration, policy.getBackoffRetries() - 1L);
                  this.recoverDmlConnection();
                  this.waitForNonTransientRedoLog();
                  this.createLogMinerSession();
                  return;
               } catch (OracleCDCRecoverableException var7) {
                  if ((long)(iteration + 1) == policy.getBackoffRetries()) {
                     LOG.error("Error while recovering LogMiner session. Try {} out of {}", new Object[]{iteration, policy.getBackoffRetries() - 1L, var7});
                     throw new OracleCDCUnrecoverableException(var7);
                  }

                  LOG.warn("LogMiner session recovery failure {} out of {}", new Object[]{iteration, policy.getBackoffRetries() - 1L, var7});
                  ++iteration;
                  continue;
               }
            }

            LOG.info("Shutdown in progress. Ignoring starting Generator Task request...");
            return;
         }

         return;
      }
   }

   private void waitForNonTransientRedoLog() throws OracleCDCRecoverableException {
      LOG.debug("Waiting {} initial milliseconds for database redo logs cleanup...", 2000L);

      try {
         Thread.sleep(2000L);
      } catch (InterruptedException var7) {
         Thread.currentThread().interrupt();
      }

      boolean wasTransient = false;

      for(int i = 0; (long)i < 30L && !((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested(); ++i) {
         int transientOnlineLogs = this.countTransientOnlineLogs();
         if (transientOnlineLogs <= 0) {
            break;
         }

         wasTransient = true;
         LOG.debug("Waiting {} milliseconds for database redo logs cleanup...", 2000L);

         try {
            Thread.sleep(2000L);
         } catch (InterruptedException var6) {
            Thread.currentThread().interrupt();
         }
      }

      if (wasTransient && !((Source.Context)this.getContext()).isStopped() && !this.getLogMinerWorkerState().isShutdownRequested()) {
         LOG.debug("Waiting {} final milliseconds for database redo logs cleanup...", 2000L);

         try {
            Thread.sleep(2000L);
         } catch (InterruptedException var5) {
            Thread.currentThread().interrupt();
         }
      }

   }

   public int countTransientOnlineLogs() throws OracleCDCRecoverableException {
      try {
         LOG.debug("Obtaining number of transient online redo logs......");
         Jdbi jdbi = Jdbi.create(this.getDmlConnection());
         Optional optional = (Optional)jdbi.withHandle((handle) -> {
            return handle.createQuery(OracleCDCStatement.SELECT_COUNT_TRANSIENT_ONLINE_LOGS.statement()).mapTo(Integer.class).findOne();
         });
         return optional.isPresent() ? (Integer)optional.get() : 0;
      } catch (Exception var3) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_15, var3, new Object[]{var3.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_15, new Object[]{var3}));
      }
   }

   private Connection recoverDmlConnection() throws OracleCDCUnrecoverableException {
      if (((Source.Context)this.getContext()).isStopped() || this.getLogMinerWorkerState().isShutdownRequested()) {
         LOG.info("Shutdown in progress. Ignoring dml database connection ping request...");
      }

      return this.dmlConnectionBodyguard.pingSession(ConnectionBodyguard.SessionClient.STAGE_SESSION, this.getContext(), this.getLogMinerWorkerState());
   }

   private Connection getDmlConnection() throws OracleCDCUnrecoverableException {
      return this.dmlConnectionBodyguard.getSession(ConnectionBodyguard.SessionClient.STAGE_SESSION, this.getContext(), this.getLogMinerWorkerState());
   }

   private Connection getDdlConnection() throws OracleCDCUnrecoverableException {
      return this.ddlConnectionBodyguard.getSession(ConnectionBodyguard.SessionClient.STAGE_SESSION, this.getContext(), this.getLogMinerWorkerState());
   }

   public void addToStageExceptionsQueue(Exception exception) {
      LOG.error("Trying to add the following exception in the stage exceptions queue", exception);

      try {
         while(!this.asynchronousExceptions.offer(exception, 1L, TimeUnit.SECONDS) && !((Source.Context)this.getContext()).isStopped()) {
         }
      } catch (InterruptedException var3) {
         LOG.error("Interrupted while adding the following exception in the stage exceptions to queue", exception);
         Thread.currentThread().interrupt();
      }

      LOG.error("Successfully added the following exception in the stage exceptions to queue", exception);
   }

   @VisibleForTesting
   public void setDmlConnectionBodyguard(ConnectionBodyguard dmlConnectionBodyguard) {
      this.dmlConnectionBodyguard = dmlConnectionBodyguard;
   }

   public void setDdlConnectionBodyguard(ConnectionBodyguard ddlConnectionBodyguard) {
      this.ddlConnectionBodyguard = ddlConnectionBodyguard;
   }

   public UUID getUuid() {
      return this.uuid;
   }

   private void onError(ErrorCode errorCode, Object... params) {
      if (this.getContext() != null && !((Source.Context)this.getContext()).isStopped()) {
         try {
            this.errorRecordHandler.onError(errorCode, params);
         } catch (NoReceiverErrorHandler var4) {
            LOG.error("Unable to handle error: {} - {} - ", new Object[]{errorCode, params, var4});
         }
      } else {
         LOG.error("Error handler is closed: {} - {}", errorCode, params);
      }

   }

   private void publishLineageEvent(Set<SchemaAndTable> schemaAndTableSet) {
      schemaAndTableSet.forEach((schemaAndTable) -> {
         if (this.tableSchemas.containsKey(schemaAndTable)) {
            Map<String, ColumnDescription> columnDescriptionMap = (Map)this.tableSchemas.get(schemaAndTable);
            LineageEvent event = ((Source.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
            event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.JDBC.name());
            event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.getInfo().getLabel());
            event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.hikariConfigBean.getConnectionString());
            Map props = new HashMap();
            props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.TABLE.getLabel());
            props.put(LineageEventKeyType.LEVEL_1.getLabel(), DatabaseVendor.ORACLE.name());
            props.put(LineageEventKeyType.LEVEL_2.getLabel(), schemaAndTable.getSchema());
            props.put(LineageEventKeyType.LEVEL_3.getLabel(), schemaAndTable.getTable());
            event.setProperties(props);
            List columnsList = new ArrayList();
            columnDescriptionMap.forEach((columnName, columnDescription) -> {
               Map prop = new HashMap();
               prop.put(LineageEventKeyType.FIELD_NAME.getLabel(), new ExtendedPropertyValueString(columnName));
               prop.put(LineageEventKeyType.FIELD_TYPE.getLabel(), new ExtendedPropertyValueString(TableContextUtil.nameForType(DatabaseVendor.ORACLE, columnDescription.getType())));
               columnsList.add(prop);
            });
            Map extendedProperties = new HashMap();
            extendedProperties.put(LineageEventKeyType.FIELDS.getLabel(), new ExtendedPropertyValueList(columnsList));
            event.setExtendedProperties(extendedProperties);
            ((Source.Context)this.getContext()).publishLineageEvent(event);
         }

      });
   }

   static {
      UNSUPPORTED_TO_ERR = JdbcErrors.JDBC_85.getMessage() + ". Sending to error as configured";
      UNSUPPORTED_DISCARD = JdbcErrors.JDBC_85.getMessage() + ". Discarding record as configured";
      UNSUPPORTED_SEND_TO_PIPELINE = JdbcErrors.JDBC_85.getMessage() + ". Sending to pipeline as configured";
      GET_SYSTIMESTAMP = "SELECT " + OracleCDCHelper.toCharFunction("SYSTIMESTAMP") + " FROM DUAL";
      LIKE_ESCAPE_STRING = Character.toString('/');
      forbiddenSlashPattern = Pattern.compile("/[^,_,%]", 2);
      unescapedOracleWildcard = Pattern.compile("(?<!\\/)[_,%]");
   }

   private static enum DDL_EVENT {
      CREATE,
      ALTER,
      DROP,
      TRUNCATE,
      STARTUP,
      UNKNOWN;

      // $FF: synthetic method
      private static DDL_EVENT[] $values() {
         return new DDL_EVENT[]{CREATE, ALTER, DROP, TRUNCATE, STARTUP, UNKNOWN};
      }
   }
}
