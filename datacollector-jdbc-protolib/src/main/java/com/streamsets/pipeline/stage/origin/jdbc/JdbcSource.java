package com.streamsets.pipeline.stage.origin.jdbc;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Charsets;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hasher;
import com.google.common.hash.Hashing;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueList;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueString;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.jdbc.CachedRowResultSet;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.MSOperationCode;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcSource.class);
   private static final String HIKARI_CONNECTION_CONFIG_PREFIX = "hikariConfigBean.connection.";
   private static final String JDBC_CONFIG_PREFIX = "jdbcSourceConfigBean.";
   private static final String CONNECTION_STRING = "hikariConfigBean.connection.connectionString";
   public static final String QUERY = "query";
   public static final String QUERY_PATH = "jdbcSourceConfigBean.query";
   public static final String TIMESTAMP = "timestamp";
   public static final String ERROR = "error";
   public static final String ROW_COUNT = "rows";
   public static final String SOURCE_OFFSET = "offset";
   private static final String OFFSET_COLUMN = "jdbcSourceConfigBean.offsetColumn";
   private static final String INITIAL_OFFSET = "jdbcSourceConfigBean.initialOffset";
   private static final String QUERY_INTERVAL_EL = "jdbcSourceConfigBean.queryInterval";
   private static final String TXN_ID_COLUMN_NAME = "jdbcSourceConfigBean.txnIdColumnName";
   private static final String TXN_MAX_SIZE = "jdbcSourceConfigBean.txnMaxSize";
   private static final String JDBC_NS_HEADER_PREFIX = "jdbcSourceConfigBean.jdbcNsHeaderPrefix";
   private static final HashFunction HF = Hashing.sha256();
   private static final Pattern OFFSET_PATTERN = Pattern.compile("\\$\\{(offset|OFFSET)}");
   private static final Pattern SINGLE_QUOTED_OFFSET_PATTERN = Pattern.compile("'\\$\\{(offset|OFFSET)}'");
   private static final Pattern DOUBLE_QUOTED_OFFSET_PATTERN = Pattern.compile("\"\\$\\{(offset|OFFSET)}\"");
   private final boolean isIncrementalMode;
   private final String query;
   private final String initialOffset;
   private final String offsetColumn;
   private final String txnColumnName;
   private final int txnMaxSize;
   private final JdbcRecordType jdbcRecordType;
   private final CommonSourceConfigBean commonSourceConfigBean;
   private final HikariPoolConfigBean hikariConfigBean;
   private final boolean createJDBCNsHeaders;
   private final String jdbcNsHeaderPrefix;
   private final boolean disableValidation;
   private final UnknownTypeAction unknownTypeAction;
   private ErrorRecordHandler errorRecordHandler;
   private long queryIntervalMillis = Long.MIN_VALUE;
   private HikariDataSource dataSource = null;
   private Connection connection = null;
   private ResultSet resultSet = null;
   private Statement statement = null;
   private long lastQueryCompletedTime = 0L;
   private String preparedQuery;
   private int queryRowCount = 0;
   private int numQueryErrors = 0;
   private SQLException firstQueryException = null;
   private long noMoreDataRecordCount = 0L;
   private String tableNames;
   private boolean shouldFire = true;
   private boolean firstTime = true;
   private boolean haveNext = true;
   private final JdbcUtil jdbcUtil = UtilsProvider.getJdbcUtil();
   private boolean checkBatchSize = true;

   public JdbcSource(boolean isIncrementalMode, String query, String initialOffset, String offsetColumn, boolean disableValidation, String txnColumnName, int txnMaxSize, JdbcRecordType jdbcRecordType, CommonSourceConfigBean commonSourceConfigBean, boolean createJDBCNsHeaders, String jdbcNsHeaderPrefix, HikariPoolConfigBean hikariConfigBean, UnknownTypeAction unknownTypeAction, long queryInterval) {
      this.isIncrementalMode = isIncrementalMode;
      this.query = query;
      this.initialOffset = initialOffset;
      this.offsetColumn = offsetColumn;
      this.disableValidation = disableValidation;
      this.queryIntervalMillis = 1000L * queryInterval;
      this.txnColumnName = txnColumnName;
      this.txnMaxSize = txnMaxSize;
      this.commonSourceConfigBean = commonSourceConfigBean;
      this.jdbcRecordType = jdbcRecordType;
      this.hikariConfigBean = hikariConfigBean;
      this.createJDBCNsHeaders = createJDBCNsHeaders;
      this.jdbcNsHeaderPrefix = jdbcNsHeaderPrefix;
      this.unknownTypeAction = unknownTypeAction;
   }

   protected List init() {
      if (this.disableValidation) {
         LOG.warn("JDBC Origin initialized with Validation Disabled.");
      }

      Source.Context context = (Source.Context)this.getContext();
      this.errorRecordHandler = new DefaultErrorRecordHandler(context);
      List issues = new ArrayList(this.hikariConfigBean.validateConfigs(context));
      issues.addAll(this.commonSourceConfigBean.validateConfigs(context));
      if (this.isIncrementalMode) {
         if (StringUtils.isEmpty(this.offsetColumn)) {
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.offsetColumn", JdbcInitErrors.JDBC_INIT_16, new Object[0]));
         }

         if (StringUtils.isEmpty(this.initialOffset)) {
            issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.initialOffset", JdbcInitErrors.JDBC_INIT_17, new Object[0]));
         }

         String formattedOffsetColumn = Pattern.quote(this.offsetColumn.toUpperCase());
         Pattern offsetColumnInWhereAndOrderByClause = Pattern.compile(String.format("(?s).*\\bWHERE\\b.*(\\b%s\\b).*\\bORDER BY\\b.*\\b%s\\b.*", formattedOffsetColumn, formattedOffsetColumn));
         if (!this.disableValidation) {
            String upperCaseQuery = this.query.toUpperCase();
            if (upperCaseQuery.isEmpty()) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.query", JdbcInitErrors.JDBC_INIT_46, new Object[0]));
            } else {
               boolean checkOffsetColumnInWhereOrder = true;
               if (!upperCaseQuery.contains("WHERE")) {
                  issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.query", JdbcInitErrors.JDBC_INIT_15, new Object[]{"WHERE"}));
                  checkOffsetColumnInWhereOrder = false;
               }

               if (!upperCaseQuery.contains("ORDER BY")) {
                  issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.query", JdbcInitErrors.JDBC_INIT_15, new Object[]{"ORDER BY"}));
                  checkOffsetColumnInWhereOrder = false;
               }

               if (checkOffsetColumnInWhereOrder && !offsetColumnInWhereAndOrderByClause.matcher(upperCaseQuery).matches()) {
                  issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.query", JdbcInitErrors.JDBC_INIT_47, new Object[]{this.offsetColumn}));
               }
            }
         }
      }

      if (this.createJDBCNsHeaders && !this.jdbcNsHeaderPrefix.endsWith(".")) {
         issues.add(context.createConfigIssue(Groups.ADVANCED.name(), "jdbcSourceConfigBean.jdbcNsHeaderPrefix", JdbcInitErrors.JDBC_INIT_09, new Object[0]));
      }

      Properties driverProps = new Properties();

      try {
         driverProps = this.hikariConfigBean.getDriverProperties();
         if (null == this.dataSource) {
            this.dataSource = this.jdbcUtil.createDataSourceForRead(this.hikariConfigBean);
         }
      } catch (StageException var13) {
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var13.getErrorCode(), var13.getParams()));
      }

      if (issues.isEmpty() && !this.disableValidation) {
         Map<String, String> columnsInfo = new HashMap();
         String schemaName;
         if (!this.disableValidation) {
            try {
               Connection validationConnection = this.dataSource.getConnection();

               try {
                  DatabaseMetaData dbMetadata = validationConnection.getMetaData();
                  this.supportsScrollableCursor(issues, context, dbMetadata);
                  Statement statement = validationConnection.createStatement();

                  try {
                     statement.setFetchSize(1);
                     statement.setMaxRows(1);
                     schemaName = this.prepareQuery(this.query, this.initialOffset);
                     this.executeValidationQuery(issues, context, statement, schemaName, columnsInfo);
                  } catch (Throwable var14) {
                     if (statement != null) {
                        try {
                           statement.close();
                        } catch (Throwable var12) {
                           var14.addSuppressed(var12);
                        }
                     }

                     throw var14;
                  }

                  if (statement != null) {
                     statement.close();
                  }
               } catch (Throwable var15) {
                  if (validationConnection != null) {
                     try {
                        validationConnection.close();
                     } catch (Throwable var11) {
                        var15.addSuppressed(var11);
                     }
                  }

                  throw var15;
               }

               if (validationConnection != null) {
                  validationConnection.close();
               }
            } catch (SQLException var16) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var16);
               ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var16);
               LOG.error(ErrorLogFormatter.formatException(errorCode, var16, new Object[]{errorInformation}));
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", errorCode, new Object[]{errorInformation}));
            } catch (StageException var17) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connection.connectionString", var17.getErrorCode(), var17.getParams()));
            }
         }

         if (issues.isEmpty()) {
            LineageEvent event = ((Source.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
            event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.query);
            event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.JDBC.name());
            Map props = new HashMap();
            props.put("Connection String", this.hikariConfigBean.getConnectionString());
            props.put("Offset Column", this.offsetColumn);
            props.put("Is Incremental Mode", this.isIncrementalMode ? "true" : "false");
            if (!StringUtils.isEmpty(this.tableNames)) {
               event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.hikariConfigBean.getConnectionString() + " " + this.tableNames);
               props.put("Table Names", this.tableNames);
            } else {
               event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.hikariConfigBean.getConnectionString());
            }

            props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.TABLE.getLabel());
            String dataBaseName = this.dataSource.getCatalog();
            props.put(LineageEventKeyType.LEVEL_1.getLabel(), dataBaseName == null ? LineageEventValueType.NONE.getLabel() : dataBaseName);
            schemaName = this.dataSource.getSchema();
            props.put(LineageEventKeyType.LEVEL_2.getLabel(), schemaName == null ? LineageEventValueType.NONE.getLabel() : schemaName);
            props.put(LineageEventKeyType.LEVEL_3.getLabel(), this.tableNames);
            if (!columnsInfo.isEmpty()) {
               List columnsList = new ArrayList();
               columnsInfo.forEach((label, type) -> {
                  Map prop = new HashMap();
                  prop.put(LineageEventKeyType.FIELD_NAME.getLabel(), new ExtendedPropertyValueString(label));
                  prop.put(LineageEventKeyType.FIELD_TYPE.getLabel(), new ExtendedPropertyValueString(type));
                  columnsList.add(prop);
               });
               Map extendedProperties = new HashMap();
               extendedProperties.put(LineageEventKeyType.FIELDS.getLabel(), new ExtendedPropertyValueList(columnsList));
               event.setExtendedProperties(extendedProperties);
            }

            Iterator var27 = driverProps.stringPropertyNames().iterator();

            while(var27.hasNext()) {
               String n = (String)var27.next();
               props.put(n, driverProps.getProperty(n));
            }

            event.setProperties(props);
            ((Source.Context)this.getContext()).publishLineageEvent(event);
         }

         this.shouldFire = true;
         this.firstTime = true;
         this.haveNext = false;
         return issues;
      } else {
         return issues;
      }
   }

   private void supportsScrollableCursor(List issues, Source.Context context, DatabaseMetaData dbMetadata) throws SQLException {
      if (!this.txnColumnName.isEmpty() && !dbMetadata.supportsResultSetType(1004)) {
         LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_30, new Object[0]));
         issues.add(context.createConfigIssue(Groups.CDC.name(), "jdbcSourceConfigBean.txnIdColumnName", JdbcErrors.JDBC_30, new Object[0]));
      }

   }

   private void executeValidationQuery(List issues, Source.Context context, Statement statement, String preparedQuery, Map columnsInfo) {
      try {
         ResultSet rs = statement.executeQuery(preparedQuery);

         try {
            this.validateResultSetMetadata(issues, context, rs, columnsInfo);
         } catch (Throwable var10) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (rs != null) {
            rs.close();
         }
      } catch (SQLException var11) {
         String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var11);
         LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_14, var11, new Object[]{preparedQuery, errorInfo}));
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.query", JdbcInitErrors.JDBC_INIT_14, new Object[]{preparedQuery, errorInfo}));
      }

   }

   private void validateResultSetMetadata(List issues, Source.Context context, ResultSet rs, Map columnsInfo) {
      Set allTables = new HashSet();

      try {
         ResultSetMetaData metadata = rs.getMetaData();
         int columnIdx = metadata.getColumnCount() + 1;

         while(true) {
            --columnIdx;
            if (columnIdx <= 0) {
               if (!StringUtils.isEmpty(this.offsetColumn) && this.offsetColumn.contains(".")) {
                  issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.offsetColumn", JdbcInitErrors.JDBC_INIT_12, new Object[]{this.offsetColumn}));
               } else {
                  rs.findColumn(this.offsetColumn);
               }
               break;
            }

            String columnLabel = metadata.getColumnLabel(columnIdx);
            String columnType = metadata.getColumnTypeName(columnIdx);
            if (columnsInfo.containsKey(columnLabel)) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), "jdbcSourceConfigBean.query", JdbcInitErrors.JDBC_INIT_11, new Object[]{columnLabel}));
            } else {
               columnsInfo.put(columnLabel, columnType);
            }

            allTables.add(metadata.getTableName(columnIdx));
         }
      } catch (SQLException var10) {
         LOG.warn(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_13, new Object[]{this.offsetColumn, this.query}));
         LOG.warn(ErrorInformationRetriever.retrieveErrorCause(var10));
      }

      this.tableNames = StringUtils.join(allTables, ", ");
   }

   public void destroy() {
      this.closeQuietly(this.resultSet);
      this.closeQuietly(this.connection);
      this.closeQuietly(this.dataSource);
      super.destroy();
   }

   protected String getPreparedQuery() {
      return this.preparedQuery;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) {
      int batchSize = Math.min(this.commonSourceConfigBean.maxBatchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.commonSourceConfigBean.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(JdbcInitErrors.JDBC_INIT_44, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      String nextSourceOffset = lastSourceOffset == null ? this.initialOffset : lastSourceOffset;
      long now = System.currentTimeMillis();
      long delay = Math.max(0L, this.lastQueryCompletedTime + this.queryIntervalMillis - now);
      if (delay > 0L) {
         ((Source.Context)this.getContext()).localIdleCall(() -> {
            return ThreadUtil.sleep(Math.min(delay, 1000L));
         }, (i) -> {
            return true;
         }, "{}ms sleep remaining until next fetch.", new Object[]{Math.min(delay, 1000L)});
      } else {
         this.statement = null;
         Hasher hasher = HF.newHasher();

         try {
            int rowCount;
            String lastTransactionId;
            if (null == this.resultSet || this.resultSet.isClosed()) {
               this.closeQuietly(this.connection);
               this.connection = this.getProduceConnection();
               this.preparedQuery = this.prepareQuery(this.query, lastSourceOffset);
               if (!this.txnColumnName.isEmpty()) {
                  this.statement = this.getStatement(this.connection, 1004, 1007);
               } else {
                  this.statement = this.getStatement(this.connection, 1003, 1007);
               }

               rowCount = batchSize;
               if (this.hikariConfigBean.getConnectionString().toLowerCase().contains("mysql")) {
                  rowCount = Integer.MIN_VALUE;
               }

               LOG.debug("Using query fetch size: {}", rowCount);
               this.statement.setFetchSize(rowCount);
               if (((Source.Context)this.getContext()).isPreview()) {
                  this.statement.setMaxRows(batchSize);
               }

               LOG.trace("Executing query: {}", this.preparedQuery);
               lastTransactionId = hasher.putString(this.preparedQuery, Charsets.UTF_8).hash().toString();
               LOG.debug("Executing query: {}", lastTransactionId);
               AtomicBoolean atomicNext = new AtomicBoolean(false);
               String finalNextSourceOffset = nextSourceOffset;
               this.resultSet = (ResultSet)((Source.Context)this.getContext()).remoteIdleCall(() -> {
                  ResultSet remoteResultSet = null;

                  try {
                     remoteResultSet = new CachedRowResultSet(this.statement, this.executeQuery(this.statement, this.preparedQuery));
                  } catch (SQLException var4) {
                     this.catchSQLException(var4, finalNextSourceOffset);
                  }

                  return remoteResultSet;
               }, (remoteResultSet) -> {
                  boolean result = false;
                  if (remoteResultSet != null) {
                     try {
                        atomicNext.set(remoteResultSet.next());
                        result = !atomicNext.get();
                     } catch (SQLException var6) {
                        this.catchSQLException(var6, finalNextSourceOffset);
                     }
                  }

                  return result;
               }, "Executing JDBC query {} ", new Object[]{this.query});
               this.haveNext = atomicNext.get();
               this.queryRowCount = 0;
               this.numQueryErrors = 0;
               this.firstQueryException = null;
            }

            rowCount = 0;

            for(lastTransactionId = ""; this.continueReading(rowCount, batchSize) && this.haveNext; this.haveNext = this.resultSet.next()) {
               Record record = this.processRow(this.resultSet, (long)rowCount);
               if (null != record) {
                  if (!this.txnColumnName.isEmpty()) {
                     String newTransactionId = this.resultSet.getString(this.txnColumnName);
                     if (lastTransactionId.isEmpty()) {
                        lastTransactionId = newTransactionId;
                        batchMaker.addRecord(record, new String[0]);
                     } else {
                        if (!lastTransactionId.equals(newTransactionId)) {
                           this.resultSet.relative(-1);
                           break;
                        }

                        batchMaker.addRecord(record, new String[0]);
                     }
                  } else {
                     batchMaker.addRecord(record, new String[0]);
                  }
               }

               if (this.isIncrementalMode) {
                  nextSourceOffset = this.resultSet.getString(this.offsetColumn);
               } else {
                  nextSourceOffset = this.initialOffset;
               }

               ++rowCount;
               ++this.queryRowCount;
               ++this.noMoreDataRecordCount;
               this.shouldFire = true;
            }

            if (LOG.isDebugEnabled()) {
               LOG.debug("Processed rows: {}", rowCount);
            }

            if (!this.haveNext || rowCount == 0) {
               this.statement = this.resultSet.getStatement();
               this.closeQuietly(this.resultSet);
               this.closeQuietly(this.statement);
               this.closeQuietly(this.connection);
               this.lastQueryCompletedTime = System.currentTimeMillis();
               LOG.debug("Query completed at: {}", this.lastQueryCompletedTime);
               JDBCQuerySuccessEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("query", this.preparedQuery).with("timestamp", this.lastQueryCompletedTime).with("rows", (long)this.queryRowCount).with("offset", nextSourceOffset).createAndSend();
               if (!this.isIncrementalMode) {
                  this.generateNoMoreDataEvent();
               }
            }

            if (this.isIncrementalMode && rowCount == 0 && !this.haveNext && this.shouldFire && !this.firstTime) {
               this.generateNoMoreDataEvent();
               this.shouldFire = false;
            }

            this.firstTime = false;
         } catch (SQLException var15) {
            this.catchSQLException(var15, nextSourceOffset);
         }
      }

      return nextSourceOffset;
   }

   private void catchSQLException(SQLException e, String nextSourceOffset) {
      if (++this.numQueryErrors == 1) {
         this.firstQueryException = e;
      }

      String formattedError = ErrorInformationRetriever.retrieveErrorCause(e);
      LOG.error(formattedError, e);
      if (this.resultSet != null) {
         try {
            this.statement = this.resultSet.getStatement();
         } catch (SQLException var6) {
            LOG.debug("Error while getting statement from result set: {}", var6.toString(), var6);
         }

         this.closeQuietly(this.resultSet);
         this.closeQuietly(this.statement);
      }

      this.closeQuietly(this.connection);
      this.lastQueryCompletedTime = System.currentTimeMillis();
      JDBCQueryFailureEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("query", this.preparedQuery).with("timestamp", this.lastQueryCompletedTime).with("error", formattedError).with("rows", (long)this.queryRowCount).with("offset", nextSourceOffset).createAndSend();
      LOG.debug("Query '{}' failed at: {}; {} errors so far", new Object[]{this.preparedQuery, this.lastQueryCompletedTime, this.numQueryErrors});
      if (this.numQueryErrors > this.commonSourceConfigBean.numSQLErrorRetries) {
         String typeOfException = e.getClass().getSimpleName();
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(this.firstQueryException);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_77, e, new Object[]{this.numQueryErrors, typeOfException, this.preparedQuery, errorInformation}));
         throw new StageException(JdbcErrors.JDBC_77, new Object[]{this.numQueryErrors, typeOfException, this.preparedQuery, errorInformation});
      }
   }

   protected ResultSet executeQuery(Statement statement, String preparedQuery) throws SQLException {
      return statement.executeQuery(preparedQuery);
   }

   protected Statement getStatement(Connection connection, int resultSetType, int resultSetConcurrency) throws SQLException {
      return connection.createStatement(resultSetType, resultSetConcurrency);
   }

   protected Connection getProduceConnection() throws SQLException {
      return this.dataSource.getConnection();
   }

   private void generateNoMoreDataEvent() {
      NoMoreDataEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("record-count", this.noMoreDataRecordCount).createAndSend();
      this.noMoreDataRecordCount = 0L;
   }

   private boolean continueReading(int rowCount, int batchSize) {
      if (this.txnColumnName.isEmpty()) {
         return rowCount < batchSize;
      } else {
         return rowCount < this.txnMaxSize;
      }
   }

   private void closeQuietly(AutoCloseable c) {
      if (c != null) {
         try {
            c.close();
         } catch (Exception var3) {
            LOG.debug("Error while closing: {}", var3.toString(), var3);
         }
      }

   }

   @VisibleForTesting
   String prepareQuery(String query, String lastSourceOffset) {
      String offsetQuery = query;
      String offset = null == lastSourceOffset ? this.initialOffset : lastSourceOffset;
      if (this.commonSourceConfigBean.convertTimestampToString) {
         offset = isSingleQuoted(offset) ? offset : "'" + offset + "'";
         offsetQuery = SINGLE_QUOTED_OFFSET_PATTERN.matcher(query).replaceAll(offset);
         offsetQuery = DOUBLE_QUOTED_OFFSET_PATTERN.matcher(offsetQuery).replaceAll(offset);
      }

      offsetQuery = OFFSET_PATTERN.matcher(offsetQuery).replaceAll(offset);
      return offsetQuery;
   }

   protected Record processRow(ResultSet resultSet, long rowCount) throws SQLException {
      Source.Context context = (Source.Context)this.getContext();
      ResultSetMetaData md = resultSet.getMetaData();
      int numColumns = md.getColumnCount();
      LinkedHashMap fields = this.jdbcUtil.resultSetToFields(resultSet, this.commonSourceConfigBean, this.errorRecordHandler, this.unknownTypeAction, null, this.hikariConfigBean.getVendor());
      if (this.jdbcUtil.getErrorParsingSQL()) {
         return null;
      } else if (fields.size() != numColumns) {
         this.errorRecordHandler.onError(JdbcErrors.JDBC_35, new Object[]{fields.size(), numColumns});
         return null;
      } else {
         String recordContext = StringUtils.substring(this.query.replaceAll("[\n\r]", ""), 0, 100) + "::rowCount:" + rowCount + (StringUtils.isEmpty(this.offsetColumn) ? "" : ":" + resultSet.getString(this.offsetColumn));
         Record record = context.createRecord(recordContext);
         if (this.jdbcRecordType == JdbcRecordType.LIST_MAP) {
            record.set(Field.createListMap(fields));
         } else if (this.jdbcRecordType == JdbcRecordType.MAP) {
            record.set(Field.create(fields));
         } else {
            List row = new ArrayList();
            Iterator var11 = fields.entrySet().iterator();

            while(var11.hasNext()) {
               Map.Entry fieldInfo = (Map.Entry)var11.next();
               Map cell = new HashMap();
               cell.put("header", Field.create((String)fieldInfo.getKey()));
               cell.put("value", (Field)fieldInfo.getValue());
               row.add(Field.create(cell));
            }

            record.set(Field.create(row));
         }

         if (this.createJDBCNsHeaders) {
            this.jdbcUtil.setColumnSpecificHeaders(record, Collections.emptySet(), md, this.jdbcNsHeaderPrefix);
         }

         if (this.hikariConfigBean.getConnectionString().startsWith("jdbc:sqlserver")) {
            MSOperationCode.addOperationCodeToRecordHeader(record);
         }

         return record;
      }
   }

   private static boolean isSingleQuoted(String s) {
      return s.startsWith("'") && s.endsWith("'");
   }
}
