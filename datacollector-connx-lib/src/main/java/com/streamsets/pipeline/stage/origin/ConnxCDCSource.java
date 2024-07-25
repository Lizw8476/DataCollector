package com.streamsets.pipeline.stage.origin;

import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.config.CONNXCDCDeleteEvent;
import com.streamsets.pipeline.stage.config.CONNXCDCInsertEvent;
import com.streamsets.pipeline.stage.config.CONNXCDCUpdateEvent;
import com.streamsets.pipeline.stage.config.CONNXFinalizeEvent;
import com.streamsets.pipeline.stage.config.CONNXSavePointEvent;
import com.streamsets.pipeline.stage.config.ConnXException;
import com.streamsets.pipeline.stage.config.ConnxCDCSourceConfigBean;
import com.streamsets.pipeline.stage.config.Errors;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.Groups;
import com.streamsets.pipeline.stage.origin.jdbc.JDBCQueryFailureEvent;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConnxCDCSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(ConnxCDCSource.class);
   private static final String HIKARI_CONFIG_PREFIX = "hikariConfigBean.";
   private static final String CONNECTION_STRING = "hikariConfigBean.connectionString";
   private static final String TRANSFORM = "transform";
   public static final String QUERY = "query";
   public static final String TIMESTAMP = "timestamp";
   public static final String ERROR = "error";
   public static final String ROW_COUNT = "rows";
   public static final String SOURCE_OFFSET = "offset";
   private static final String QUERY_INTERVAL_EL = "queryInterval";
   private static final String JDBC_NS_HEADER_PREFIX = "jdbcNsHeaderPrefix";
   private static final HashFunction HF = Hashing.sha256();
   private final String transform;
   private final CommonSourceConfigBean commonSourceConfigBean;
   private final HikariPoolConfigBean hikariConfigBean;
   private final boolean createJDBCNsHeaders;
   private final String jdbcNsHeaderPrefix;
   private final UnknownTypeAction unknownTypeAction;
   private ErrorRecordHandler errorRecordHandler;
   private long queryIntervalMillis = Long.MIN_VALUE;
   private HikariDataSource dataSource = null;
   private long lastQueryCompletedTime = 0L;
   private int queryRowCount = 0;
   private int numQueryErrors = 0;
   private SQLException firstQueryException = null;
   private boolean haveNext = true;
   private boolean transformIsGroup = false;
   private final JdbcUtil jdbcUtil = UtilsProvider.getJdbcUtil();
   private boolean checkBatchSize = true;
   private BatchContext batchContext;
   private BatchMaker batchMaker;
   private int batchRecordCount;
   private List queries;
   private List transformsInGroup;
   private List groupQueries;

   public ConnxCDCSource(ConnxCDCSourceConfigBean connxCDCSourceConfigBean, CommonSourceConfigBean commonSourceConfigBean, HikariPoolConfigBean hikariConfigBean) {
      this.transform = connxCDCSourceConfigBean.transform.trim().replace("'", "''");
      this.queryIntervalMillis = 1000L * connxCDCSourceConfigBean.queryInterval;
      this.commonSourceConfigBean = commonSourceConfigBean;
      this.hikariConfigBean = hikariConfigBean;
      this.createJDBCNsHeaders = connxCDCSourceConfigBean.createJDBCNsHeaders;
      this.jdbcNsHeaderPrefix = connxCDCSourceConfigBean.jdbcNsHeaderPrefix;
      this.unknownTypeAction = connxCDCSourceConfigBean.unknownTypeAction;
   }

   protected void checkCONNXVersion(Connection connection, Statement statement, List issues) {
      String configQuery = ConnxQueries.CONNX_GET_VERSION.getQuery();
      LOG.debug("Executing validation query: {}", configQuery);

      try {
         ResultSet resultSet = this.executeQuery(statement, configQuery);

         try {
            if (resultSet.next()) {
               int majorVersion = resultSet.getInt(1);
               int minorVersion = resultSet.getInt(2);
               int buildVersion = resultSet.getInt(3);
               if (majorVersion <= 14 && minorVersion <= 80 && buildVersion < 23301) {
                  LOG.error(Errors.CONNX_03.getMessage(), this.transform);
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "transform", Errors.CONNX_03, new Object[]{this.transform}));
               }
            }
         } catch (Throwable var10) {
            if (resultSet != null) {
               try {
                  resultSet.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (resultSet != null) {
            resultSet.close();
         }
      } catch (Exception var11) {
         LOG.error(Errors.CONNX_02.getMessage(), var11.getMessage());
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "transform", Errors.CONNX_02, new Object[]{var11.getMessage()}));
      }

   }

   protected void checkGroupIsValid(Connection connection, Statement statement, List issues) {
      String configQuery = ConnxQueries.CONNX_GET_GROUP.getQuery(this.transform);
      LOG.debug("Executing validation query: {}", configQuery);

      try {
         ResultSet resultSet = this.executeQuery(statement, configQuery);

         try {
            if (!resultSet.next()) {
               LOG.error(Errors.CONNX_01.getMessage(), this.transform);
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "transform", Errors.CONNX_01, new Object[]{this.transform}));
            } else {
               this.transformIsGroup = true;
               this.transformsInGroup = new ArrayList();
               configQuery = ConnxQueries.CONNX_GET_TRANSFORMS_IN_GROUP.getQuery(this.transform);
               LOG.debug("Executing validation query: {}", configQuery);

               try {
                  ResultSet resultListOfTransforms = this.executeQuery(statement, configQuery);

                  try {
                     while(resultListOfTransforms.next()) {
                        this.transformsInGroup.add(resultListOfTransforms.getString(1).trim());
                     }
                  } catch (Throwable var11) {
                     if (resultListOfTransforms != null) {
                        try {
                           resultListOfTransforms.close();
                        } catch (Throwable var10) {
                           var11.addSuppressed(var10);
                        }
                     }

                     throw var11;
                  }

                  if (resultListOfTransforms != null) {
                     resultListOfTransforms.close();
                  }
               } catch (Exception var12) {
                  LOG.error(Errors.CONNX_02.getMessage(), var12.getMessage());
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "transform", Errors.CONNX_02, new Object[]{var12.getMessage()}));
               }
            }

            this.checkCONNXVersion(connection, statement, issues);
         } catch (Throwable var13) {
            if (resultSet != null) {
               try {
                  resultSet.close();
               } catch (Throwable var9) {
                  var13.addSuppressed(var9);
               }
            }

            throw var13;
         }

         if (resultSet != null) {
            resultSet.close();
         }
      } catch (Exception var14) {
         LOG.error(Errors.CONNX_02.getMessage(), var14.getMessage());
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "transform", Errors.CONNX_02, new Object[]{var14.getMessage()}));
      }

   }

   protected List init() {
      PushSource.Context context = (PushSource.Context)this.getContext();
      this.errorRecordHandler = new DefaultErrorRecordHandler(context, this.batchContext);
      List issues = new ArrayList(this.hikariConfigBean.validateConfigs(context));
      issues.addAll(this.commonSourceConfigBean.validateConfigs(context));
      if (this.createJDBCNsHeaders && !this.jdbcNsHeaderPrefix.endsWith(".")) {
         issues.add(context.createConfigIssue(Groups.ADVANCED.name(), "jdbcNsHeaderPrefix", JdbcInitErrors.JDBC_INIT_09, new Object[0]));
      }

      Properties driverProps = new Properties();

      try {
         driverProps = this.hikariConfigBean.getDriverProperties();
         if (null == this.dataSource) {
            this.dataSource = this.jdbcUtil.createDataSourceForRead(this.hikariConfigBean);
         }
      } catch (StageException var14) {
         LOG.error(JdbcErrors.JDBC_00.getMessage(), var14.getMessage(), var14);
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "hikariConfigBean.connectionString", var14.getErrorCode(), var14.getParams()));
      }

      if (!issues.isEmpty()) {
         return issues;
      } else {
         String configQuery = ConnxQueries.CONNX_GET_TRANSFORM.getQuery(this.transform);

         try {
            Connection connection = this.dataSource.getConnection();

            try {
               Statement statement = connection.createStatement(1003, 1007);

               try {
                  boolean possibleGroup = true;
                  LOG.debug("Executing validation query: {}", configQuery);

                  try {
                     ResultSet resultSet = this.executeQuery(statement, configQuery);

                     try {
                        if (resultSet.next()) {
                           possibleGroup = false;
                        }
                     } catch (Throwable var15) {
                        if (resultSet != null) {
                           try {
                              resultSet.close();
                           } catch (Throwable var13) {
                              var15.addSuppressed(var13);
                           }
                        }

                        throw var15;
                     }

                     if (resultSet != null) {
                        resultSet.close();
                     }
                  } catch (Exception var16) {
                     LOG.error(Errors.CONNX_02.getMessage(), var16.getMessage());
                     issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "transform", Errors.CONNX_02, new Object[]{var16.getMessage()}));
                  }

                  if (possibleGroup) {
                     this.checkGroupIsValid(connection, statement, issues);
                  }
               } catch (Throwable var17) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var12) {
                        var17.addSuppressed(var12);
                     }
                  }

                  throw var17;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var18) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var11) {
                     var18.addSuppressed(var11);
                  }
               }

               throw var18;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (Exception var19) {
            LOG.error(Errors.CONNX_02.getMessage(), var19.getMessage());
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "transform", Errors.CONNX_02, new Object[]{var19.getMessage()}));
         }

         if (!issues.isEmpty()) {
            return issues;
         } else {
            LineageEvent event = ((PushSource.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
            event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.transform);
            event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.JDBC.name());
            Map props = new HashMap();
            props.put("Connection String", this.hikariConfigBean.getConnectionString());
            event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.hikariConfigBean.getConnectionString());
            Iterator var24 = driverProps.stringPropertyNames().iterator();

            while(var24.hasNext()) {
               String n = (String)var24.next();
               props.put(n, driverProps.getProperty(n));
            }

            event.setProperties(props);
            ((PushSource.Context)this.getContext()).publishLineageEvent(event);
            if (this.transformIsGroup) {
               this.groupQueries = new ArrayList();
               Iterator var21 = this.transformsInGroup.iterator();

               while(var21.hasNext()) {
                  String transformNameInGroup = (String)var21.next();
                  TransformGroupQueryBundle bundle = new TransformGroupQueryBundle();
                  bundle.insertSQL = ConnxQueries.CONNX_GET_CDC_CHANGES.getQuery(transformNameInGroup, "inserts");
                  bundle.updateSQL = ConnxQueries.CONNX_GET_CDC_CHANGES.getQuery(transformNameInGroup, "updates");
                  bundle.deleteSQL = ConnxQueries.CONNX_GET_CDC_CHANGES.getQuery(transformNameInGroup, "deletes");
                  bundle.finalizeSQL = ConnxQueries.CONNX_CDC_FINALIZE.getQuery(transformNameInGroup);
                  this.groupQueries.add(bundle);
               }
            } else {
               this.queries = new ArrayList();
               this.queries.add(ConnxQueries.CONNX_GET_CDC_CHANGES.getQuery(this.transform, "inserts"));
               this.queries.add(ConnxQueries.CONNX_GET_CDC_CHANGES.getQuery(this.transform, "updates"));
               this.queries.add(ConnxQueries.CONNX_GET_CDC_CHANGES.getQuery(this.transform, "deletes"));
            }

            this.haveNext = false;
            return issues;
         }
      }
   }

   public void destroy() {
      this.closeQuietly(this.dataSource);
      super.destroy();
   }

   private void performACDQuery(String query, int batchSize, int operationType, int maxBatchSize) throws ConnXException {
      try {
         Connection connection = this.dataSource.getConnection();
         Statement statement = connection.createStatement(1003, 1007);
         LOG.debug("Using query fetch size: {}", batchSize);
         statement.setFetchSize(batchSize);
         if (((PushSource.Context)this.getContext()).isPreview()) {
            statement.setMaxRows(batchSize);
         }

         LOG.debug("Executing query: {}", query);
         ResultSet resultSet = this.executeQuery(statement, query);
         this.haveNext = resultSet.next();
         this.queryRowCount = 0;
         this.numQueryErrors = 0;
         this.firstQueryException = null;

         int rowCount;
         for(rowCount = 0; this.haveNext; this.haveNext = resultSet.next()) {
            Record record = this.processRow(resultSet, (long)rowCount, operationType);
            if (null != record) {
               this.batchMaker.addRecord(record, new String[0]);
            }

            if (++this.batchRecordCount >= maxBatchSize) {
               this.cycleBatch();
            }

            ++rowCount;
            ++this.queryRowCount;
         }

         if (LOG.isDebugEnabled()) {
            LOG.debug("Processed rows: {}", rowCount);
         }

         if (!this.haveNext || rowCount == 0) {
            statement = resultSet.getStatement();
            this.closeQuietly(resultSet);
            this.closeQuietly(statement);
            this.closeQuietly(connection);
            this.lastQueryCompletedTime = System.currentTimeMillis();
            LOG.debug("Query completed at: {}", this.lastQueryCompletedTime);
            switch (operationType) {
               case 1:
               case 4:
                  CONNXCDCInsertEvent.EVENT_CREATOR.create(this.getContext(), this.batchContext).with("query", query).with("timestamp", this.lastQueryCompletedTime).with("rows", (long)this.queryRowCount).createAndSend();
                  break;
               case 2:
                  CONNXCDCDeleteEvent.EVENT_CREATOR.create(this.getContext(), this.batchContext).with("query", query).with("timestamp", this.lastQueryCompletedTime).with("rows", (long)this.queryRowCount).createAndSend();
                  break;
               case 3:
                  CONNXCDCUpdateEvent.EVENT_CREATOR.create(this.getContext(), this.batchContext).with("query", query).with("timestamp", this.lastQueryCompletedTime).with("rows", (long)this.queryRowCount).createAndSend();
            }
         }

      } catch (SQLException var11) {
         throw new ConnXException(query, var11);
      }
   }

   private void cycleBatch() {
      if (!((PushSource.Context)this.getContext()).processBatch(this.batchContext)) {
         throw new StageException(Errors.CONNX_04, new Object[0]);
      } else {
         this.batchContext = ((PushSource.Context)this.getContext()).startBatch();
         this.batchMaker = this.batchContext.getBatchMaker();
         this.batchRecordCount = 0;
      }
   }

   private void performCDCQuery(String query, boolean isFinalizeStatement) throws ConnXException {
      try {
         LOG.debug("Executing query: {}", query);
         Connection connection = this.dataSource.getConnection();
         Statement statement = connection.createStatement(1003, 1007);
         ResultSet resultSet = this.executeQuery(statement, query);
         long CDCQueryCompletedTime = System.currentTimeMillis();
         resultSet.next();
         if (Integer.parseInt(resultSet.getString(1).trim()) > 0) {
            throw new SQLException("DataSync Transform [" + this.transform + "] failed.  Please check the datasync log file.");
         } else {
            this.closeQuietly(resultSet);
            this.closeQuietly(statement);
            this.closeQuietly(connection);
            if (isFinalizeStatement) {
               LOG.debug("Finalize Statement executed. GenerateNodMoreDataEvent!");
               CONNXFinalizeEvent.EVENT_CREATOR.create(this.getContext(), this.batchContext).with("query", query).with("timestamp", CDCQueryCompletedTime).createAndSend();
            } else {
               CONNXSavePointEvent.EVENT_CREATOR.create(this.getContext(), this.batchContext).with("query", query).with("timestamp", CDCQueryCompletedTime).createAndSend();
            }

         }
      } catch (SQLException var8) {
         throw new ConnXException(query, var8);
      }
   }

   public void produce(Map lastOffsetMap, int maxBatchSize) {
      while(!((PushSource.Context)this.getContext()).isStopped()) {
         int batchSize = Math.min(this.commonSourceConfigBean.maxBatchSize, maxBatchSize);
         this.batchRecordCount = 0;
         if (!((PushSource.Context)this.getContext()).isPreview() && this.checkBatchSize && this.commonSourceConfigBean.maxBatchSize > maxBatchSize) {
            ((PushSource.Context)this.getContext()).reportError(JdbcInitErrors.JDBC_INIT_44, new Object[]{maxBatchSize});
            this.checkBatchSize = false;
         }

         String transformType = this.transformIsGroup ? "Group" : "Transform";
         String initCDCQuery = this.transformIsGroup ? ConnxQueries.CONNX_CDC_INIT.getQuery(this.transform, transformType) : ConnxQueries.CONNX_CDC_INIT_NO_GROUP_SUPPORT.getQuery(this.transform);
         String deinitCDCQuery = ConnxQueries.CONNX_CDC_FINALIZE.getQuery(this.transform);
         String nextSourceOffset = "";
         long now = System.currentTimeMillis();
         long delay = Math.max(0L, this.lastQueryCompletedTime + this.queryIntervalMillis - now);
         if (delay > 0L) {
            LOG.debug("{}ms remaining until next fetch.", delay);
            ThreadUtil.sleep(Math.min(delay, 1000L));
         } else {
            try {
               this.batchContext = ((PushSource.Context)this.getContext()).startBatch();
               this.batchMaker = this.batchContext.getBatchMaker();
               LOG.debug("initCDCQuery: " + initCDCQuery);
               this.performCDCQuery(initCDCQuery, false);
               this.performCDCQuery(ConnxQueries.CONNX_REFRESH_CDD.getQuery(), false);
               if (this.transformIsGroup) {
                  int counter = 0;

                  for(Iterator var18 = this.groupQueries.iterator(); var18.hasNext(); ++counter) {
                     TransformGroupQueryBundle bundle = (TransformGroupQueryBundle)var18.next();
                     if (((PushSource.Context)this.getContext()).isStopped()) {
                        LOG.debug("State changed to stopped - exiting CDC loop.");
                        break;
                     }

                     LOG.debug("Querying inserts for transform: {}", this.transformsInGroup.get(counter));
                     this.performACDQuery(bundle.insertSQL, batchSize, 4, batchSize);
                     LOG.debug("Querying updates for transform: {}", this.transformsInGroup.get(counter));
                     this.performACDQuery(bundle.updateSQL, batchSize, 3, batchSize);
                     LOG.debug("Querying deletes for transform: {}", this.transformsInGroup.get(counter));
                     this.performACDQuery(bundle.deleteSQL, batchSize, 2, batchSize);
                     if (!((PushSource.Context)this.getContext()).isPreview()) {
                        this.performCDCQuery(bundle.finalizeSQL, true);
                     }
                  }
               } else {
                  LOG.debug("Querying inserts...");
                  this.performACDQuery((String)this.queries.get(0), batchSize, 4, batchSize);
                  LOG.debug("Querying updates...");
                  this.performACDQuery((String)this.queries.get(1), batchSize, 3, batchSize);
                  LOG.debug("Querying deletes...");
                  this.performACDQuery((String)this.queries.get(2), batchSize, 2, batchSize);
                  if (!((PushSource.Context)this.getContext()).isPreview()) {
                     this.performCDCQuery(deinitCDCQuery, true);
                  }
               }

               if (!((PushSource.Context)this.getContext()).processBatch(this.batchContext)) {
                  throw new StageException(Errors.CONNX_04, new Object[0]);
               }
            } catch (ConnXException var17) {
               if (++this.numQueryErrors == 1) {
                  this.firstQueryException = var17.getSqlException();
               }

               String formattedError = ErrorInformationRetriever.retrieveErrorCause(var17.getSqlException());
               LOG.error(formattedError, var17);
               this.lastQueryCompletedTime = System.currentTimeMillis();
               JDBCQueryFailureEvent.EVENT_CREATOR.create(this.getContext(), this.batchContext).with("query", var17.getQuery()).with("timestamp", this.lastQueryCompletedTime).with("error", formattedError).with("rows", (long)this.queryRowCount).with("offset", nextSourceOffset).createAndSend();
               LOG.debug("Query '{}' failed at: {}; {} errors so far", new Object[]{var17.getQuery(), this.lastQueryCompletedTime, this.numQueryErrors});
               if (this.numQueryErrors > this.commonSourceConfigBean.numSQLErrorRetries) {
                  String typeOfException = var17.getClass().getSimpleName();
                  String exceptionQuery = var17.getQuery();
                  String errorInformation = ErrorInformationRetriever.retrieveErrorCause(this.firstQueryException);
                  LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_77, var17, new Object[]{this.numQueryErrors, typeOfException, exceptionQuery, errorInformation}));
                  throw new StageException(JdbcErrors.JDBC_77, new Object[]{this.numQueryErrors, typeOfException, exceptionQuery, errorInformation});
               }
            }
         }
      }

   }

   protected ResultSet executeQuery(Statement statement, String query) throws SQLException {
      return statement.executeQuery(query);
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

   protected Record processRow(ResultSet resultSet, long rowCount, int operationType) throws SQLException {
      PushSource.Context context = (PushSource.Context)this.getContext();
      ResultSetMetaData md = resultSet.getMetaData();
      int numColumns = md.getColumnCount();
      LinkedHashMap fields = this.jdbcUtil.resultSetToFields(resultSet, this.commonSourceConfigBean, this.errorRecordHandler, this.unknownTypeAction, null, this.hikariConfigBean.getVendor());
      if (this.jdbcUtil.getErrorParsingSQL()) {
         return null;
      } else if (fields.size() != numColumns) {
         this.errorRecordHandler.onError(JdbcErrors.JDBC_35, new Object[]{fields.size(), numColumns});
         return null;
      } else {
         String recordContext = StringUtils.substring(this.transform.replaceAll("[\n\r]", ""), 0, 100) + "::rowCount:" + rowCount;
         Record record = context.createRecord(recordContext);
         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(operationType));
         record.set(Field.createListMap(fields));
         if (this.createJDBCNsHeaders) {
            this.jdbcUtil.setColumnSpecificHeaders(record, Collections.emptySet(), md, this.jdbcNsHeaderPrefix);
         }

         return record;
      }
   }

   public int getNumberOfThreads() {
      return 1;
   }

   static class TransformGroupQueryBundle {
      private String insertSQL;
      private String updateSQL;
      private String deleteSQL;
      private String finalizeSQL;
   }
}
