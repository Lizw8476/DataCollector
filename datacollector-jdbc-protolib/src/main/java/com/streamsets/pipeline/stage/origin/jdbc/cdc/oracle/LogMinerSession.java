package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Preconditions;
import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.lib.jdbc.OracleErrors;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.ChangeTypeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.SchemaTableConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LogMinerSessionSetup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.OracleCDCHelper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCSourceMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleErrorMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleInstanceStatus;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.ConnectionBodyguard;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.Container;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.OracleInstance;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.OracleLogMinerLog;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.RedoLogBound;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error.OracleCDCRecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error.OracleCDCUnrecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.LogMinerWorkerState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.OracleCDCSourceState;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLRecoverableException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.JdbiException;
import org.jdbi.v3.core.statement.Query;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogMinerSession {
   private static final Logger LOG = LoggerFactory.getLogger(LogMinerSession.class);
   public boolean resetMode;
   private static final String CONTINUOUS_MINE_OPTION = "DBMS_LOGMNR.CONTINUOUS_MINE";
   private static final String NO_SQL_DELIMITER_OPTION = "DBMS_LOGMNR.NO_SQL_DELIMITER";
   private static final String COMMITTED_DATA_ONLY_OPTION = "DBMS_LOGMNR.COMMITTED_DATA_ONLY";
   private static final String DDL_DICT_TRACKING_OPTION = "DBMS_LOGMNR.DDL_DICT_TRACKING";
   private static final String DICT_FROM_REDO_LOGS_OPTION = "DBMS_LOGMNR.DICT_FROM_REDO_LOGS";
   private static final String DICT_FROM_ONLINE_CATALOG_OPTION = "DBMS_LOGMNR.DICT_FROM_ONLINE_CATALOG";
   private static final String STOP_LOGMNR_CMD = "BEGIN DBMS_LOGMNR.END_LOGMNR; END;";
   private static final String START_LOGMNR_CMD = "BEGIN DBMS_LOGMNR.START_LOGMNR(   {}   {}   OPTIONS => {} ); END;";
   private static final String START_TIME_ARG = "STARTTIME => TO_DATE('{}', 'DD-MM-YYYY HH24:MI:SS'),";
   private static final String END_TIME_ARG = "ENDTIME => TO_DATE('{}', 'DD-MM-YYYY HH24:MI:SS'),";
   private static final String START_SCN_ARG = "STARTSCN => {},";
   private static final String END_SCN_ARG = "ENDSCN => {},";
   private static final String DATETIME_FORMAT = "dd-MM-yyyy HH:mm:ss";
   private static final String TO_DATE_FORMAT = "DD-MM-YYYY HH24:MI:SS";
   private static final String SELECT_LOGMNR_CONTENT_QUERY = "SELECT SCN, USERNAME, OPERATION_CODE, TIMESTAMP, SQL_REDO, TABLE_NAME, {}, SEQUENCE#, CSF, XIDUSN, XIDSLT, XIDSQN, RS_ID, SSN, SEG_OWNER, ROLLBACK, ROW_ID, REDO_VALUE, UNDO_VALUE {} FROM V$LOGMNR_CONTENTS WHERE {} {}";
   private static final String COMMIT_SCN_COLUMN = "COMMIT_SCN";
   private static final String COMMIT_SCN_COLUMN_OLD = "CSCN";
   private static final String ADD_LOGFILE_NEWLIST_CMD = "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.NEW); END;";
   private static final String ADD_LOGFILE_APPEND_CMD = "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.ADDFILE); END;";
   private static final String REMOVE_LOGFILE_CMD = "BEGIN DBMS_LOGMNR.REMOVE_LOGFILE(?); END;";
   public static final String CHECK_EMPTY_STRING_EQUALS_NULL_QUERY = "select 1 from dual where '' is null";
   private static final String SELECT_REDO_LOGS_QUERY_RANGE_TIME = " SELECT NAME, NULL GROUP#, THREAD#, SEQUENCE#, " + OracleCDCHelper.toCharFunction("FIRST_TIME") + ", " + OracleCDCHelper.toCharFunction("NEXT_TIME") + ", FIRST_CHANGE#, NEXT_CHANGE#,     DICTIONARY_BEGIN, DICTIONARY_END, STATUS, 'NO' AS ONLINE_LOG, 'YES' AS ARCHIVED  FROM V$ARCHIVED_LOG  WHERE STATUS = 'A' AND STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND      ((FIRST_TIME <= :first AND NEXT_TIME >= :first) OR       (FIRST_TIME < :next AND NEXT_TIME >= :next) OR       (FIRST_TIME > :first AND NEXT_TIME < :next))  UNION  SELECT C.MEMBER, A.GROUP#, A.THREAD#, A.SEQUENCE#, " + OracleCDCHelper.toCharFunction("A.FIRST_TIME") + ", " + OracleCDCHelper.toCharFunction("(CASE WHEN A.STATUS = 'CURRENT' THEN SYSTIMESTAMP ELSE A.NEXT_TIME END)") + " as NEXT_TIME,      A.FIRST_CHANGE#, (CASE WHEN A.STATUS = 'CURRENT' THEN B.CURRENT_SCN ELSE A.NEXT_CHANGE# END) NEXT_CHANGE#,      'NO' AS DICTIONARY_BEGIN, 'NO' AS DICTIONARY_END, A.STATUS, 'YES' AS ONLINE_LOG, A.ARCHIVED  FROM V$LOG A, V$DATABASE B,      (SELECT GROUP#, MEMBER, ROW_NUMBER() OVER (PARTITION BY GROUP# ORDER BY GROUP#) AS ROWNO       FROM V$LOGFILE WHERE TYPE = 'ONLINE') C  WHERE A.GROUP# = C.GROUP# AND A.MEMBERS = C.ROWNO";
   private static final String SELECT_REDO_LOGS_ARG_FIRST = ":first";
   private static final String SELECT_REDO_LOGS_ARG_NEXT = ":next";
   private static final String SELECT_REDO_LOGS_ARG_RESETLOGS = ":resetLogsId";
   private static final String SELECT_REDO_LOGS_FOR_SCN_QUERY = " SELECT NAME, NULL GROUP#, THREAD#, SEQUENCE#, FIRST_TIME, NEXT_TIME, FIRST_CHANGE#, NEXT_CHANGE#,     DICTIONARY_BEGIN, DICTIONARY_END, STATUS, 'NO' AS ONLINE_LOG, 'YES' AS ARCHIVED  FROM V$ARCHIVED_LOG  WHERE STATUS = 'A' AND STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND      FIRST_CHANGE# <= :scn AND NEXT_CHANGE# >= :scn  UNION  SELECT C.MEMBER, A.GROUP#, A.THREAD#, A.SEQUENCE#, A.FIRST_TIME,      (CASE WHEN A.STATUS = 'CURRENT' THEN SYSTIMESTAMP ELSE A.NEXT_TIME END) NEXT_TIME,      A.FIRST_CHANGE#, (CASE WHEN A.STATUS = 'CURRENT' THEN B.CURRENT_SCN ELSE A.NEXT_CHANGE# END) NEXT_CHANGE#,      'NO' AS DICTIONARY_BEGIN, 'NO' AS DICTIONARY_END, A.STATUS, 'YES' AS ONLINE_LOG, A.ARCHIVED  FROM V$LOG A, V$DATABASE B,      (SELECT GROUP#, MEMBER, ROW_NUMBER() OVER (PARTITION BY GROUP# ORDER BY GROUP#) AS ROWNO       FROM V$LOGFILE WHERE TYPE = 'ONLINE') C  WHERE A.GROUP# = C.GROUP# AND A.MEMBERS = C.ROWNO";
   private static final String SELECT_REDO_LOGS_FOR_SCN_ARG = ":scn";
   private static final String SELECT_REDO_LOGS_FOR_SCN_RESETLOGS_ARG = ":resetLogsId";
   private static final String SELECT_DICTIONARY_END_QUERY = " SELECT NAME, NULL GROUP#, THREAD#, SEQUENCE#, FIRST_TIME, NEXT_TIME, FIRST_CHANGE#, NEXT_CHANGE#,     DICTIONARY_BEGIN, DICTIONARY_END, STATUS, 'NO' AS ONLINE_LOG, 'YES' AS ARCHIVED  FROM V$ARCHIVED_LOG  WHERE DICTIONARY_END = 'YES' AND STATUS = 'A' AND STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND        FIRST_CHANGE# = (SELECT MAX(FIRST_CHANGE#) FROM V$ARCHIVED_LOG WHERE STATUS = 'A' AND                         STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND DICTIONARY_END = 'YES' AND                         FIRST_TIME <= :time) ";
   private static final String SELECT_DICTIONARY_LOGS_QUERY = " SELECT NAME, NULL GROUP#, THREAD#, SEQUENCE#, FIRST_TIME, NEXT_TIME, FIRST_CHANGE#, NEXT_CHANGE#,     DICTIONARY_BEGIN, DICTIONARY_END, STATUS, 'NO' AS ONLINE_LOG, 'YES' AS ARCHIVED  FROM V$ARCHIVED_LOG  WHERE FIRST_CHANGE# >= (SELECT MAX(FIRST_CHANGE#) FROM V$ARCHIVED_LOG WHERE STATUS = 'A' AND                          STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND DICTIONARY_BEGIN = 'YES' AND                          FIRST_CHANGE# <= :scn AND THREAD# = :thread) AND     FIRST_CHANGE# <= :scn AND STATUS = 'A' AND STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND     THREAD# = :thread  ORDER BY FIRST_CHANGE# ";
   private static final String SELECT_DICTIONARY_TIME_ARG = ":time";
   private static final String SELECT_DICTIONARY_SCN_ARG = ":scn";
   private static final String SELECT_DICTIONARY_THREAD_ARG = ":thread";
   private static final String SELECT_DICTIONARY_RESETLOGS_ARG = ":resetLogsId";
   private static final String SELECT_ONLINE_REDO_LOGS_QUERY = " SELECT C.MEMBER, A.GROUP#, A.THREAD#, A.SEQUENCE#, A.FIRST_TIME,      (CASE WHEN A.STATUS = 'CURRENT' THEN SYSTIMESTAMP ELSE A.NEXT_TIME END) NEXT_TIME,      A.FIRST_CHANGE#, (CASE WHEN A.STATUS = 'CURRENT' THEN B.CURRENT_SCN ELSE A.NEXT_CHANGE# END) NEXT_CHANGE#,      'NO' AS DICTIONARY_BEGIN, 'NO' AS DICTIONARY_END, A.STATUS, 'YES' AS ONLINE_LOG, A.ARCHIVED  FROM V$LOG A, V$DATABASE B,      (SELECT GROUP#, MEMBER, ROW_NUMBER() OVER (PARTITION BY GROUP# ORDER BY GROUP#) AS ROWNO       FROM V$LOGFILE WHERE TYPE = 'ONLINE') C  WHERE A.GROUP# = C.GROUP# AND A.MEMBERS = C.ROWNO";
   @VisibleForTesting
   static final String SELECT_CURRENT_DATABASE_INCARNATION_QUERY = "SELECT RESETLOGS_ID FROM V$DATABASE_INCARNATION WHERE STATUS = 'CURRENT'";
   private static final String TIMESTAMP_COLUMN = "TIMESTAMP";
   private static final String SELECT_TIMESTAMP_FOR_SCN = "SELECT " + OracleCDCHelper.toCharFunction("TIMESTAMP") + " as " + "TIMESTAMP" + " FROM V$LOGMNR_CONTENTS WHERE SCN >= ? ORDER BY SCN";
   private static final String SELECT_LOGMNR_LOGS_QUERY = "SELECT * FROM V$LOGMNR_LOGS ORDER BY LOW_SCN";
   public static final String SELECT_TABLE_PERMISION_QUERY = "SELECT TABLE_NAME FROM ROLE_TAB_PRIVS  WHERE ROLE IN (SELECT ROLE FROM ROLE_ROLE_PRIVS CONNECT BY PRIOR GRANTED_ROLE = ROLE START WITH ROLE IN (SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER) UNION SELECT GRANTED_ROLE FROM ROLE_ROLE_PRIVS CONNECT BY PRIOR GRANTED_ROLE = ROLE START WITH ROLE IN (SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER)) AND PRIVILEGE = 'SELECT' AND TABLE_NAME IN ({}) UNION SELECT TABLE_NAME FROM USER_TAB_PRIVS WHERE GRANTEE = USER AND PRIVILEGE = 'SELECT' AND TABLE_NAME IN ({}) UNION SELECT TABLE_NAME FROM USER_TABLES WHERE TABLE_NAME IN ({})";
   public static final String SELECT_EXECUTE_CATALOG_ROLE_QUERY = "SELECT GRANTED_ROLE FROM (SELECT * FROM ROLE_ROLE_PRIVS CONNECT BY PRIOR GRANTED_ROLE = ROLE START WITH ROLE IN (SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER)) WHERE GRANTED_ROLE = 'EXECUTE_CATALOG_ROLE' UNION SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER AND GRANTED_ROLE = 'EXECUTE_CATALOG_ROLE'";
   public static final String SELECT_PRIVILEGE_QUERY = "SELECT PRIVILEGE FROM ROLE_SYS_PRIVS  WHERE ROLE IN (SELECT ROLE FROM ROLE_ROLE_PRIVS CONNECT BY PRIOR GRANTED_ROLE = ROLE START WITH ROLE IN (SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER) UNION SELECT GRANTED_ROLE FROM ROLE_ROLE_PRIVS CONNECT BY PRIOR GRANTED_ROLE = ROLE START WITH ROLE IN (SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER)) AND PRIVILEGE = ? UNION SELECT PRIVILEGE FROM USER_SYS_PRIVS WHERE USERNAME = USER AND PRIVILEGE = ?";
   public static final String SELECT_LOG_MODE_QUERY = "SELECT LOG_MODE FROM V$DATABASE";
   public static final String SELECT_SUPPLEMENTAL_LOGGING_QUERY = "SELECT SUPPLEMENTAL_LOG_DATA_MIN, SUPPLEMENTAL_LOG_DATA_PK FROM V$DATABASE";
   public static final String SELECT_CDB_QUERY = "SELECT CDB FROM V$DATABASE";
   public static final String SELECT_VERSION_QUERY = "SELECT VERSION FROM V$INSTANCE";
   public static final String SELECT_DBA_ROLE_QUERY = "SELECT * FROM (SELECT ROLE FROM ROLE_ROLE_PRIVS CONNECT BY PRIOR GRANTED_ROLE = ROLE START WITH ROLE IN (SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER) UNION SELECT GRANTED_ROLE FROM ROLE_ROLE_PRIVS CONNECT BY PRIOR GRANTED_ROLE = ROLE START WITH ROLE IN (SELECT GRANTED_ROLE FROM USER_ROLE_PRIVS WHERE USERNAME = USER)) WHERE ROLE='DBA'";
   private static final String ORACLE_CDC_CLIENT_LOG_MINER_19_LONG_PATTERN = "Action: %s - Message: %s - SQL State: %s - Vendor Code: %s";
   private static final String ORACLE_CDC_CLIENT_LOG_MINER_19_SHORT_PATTERN = "Action: %s - Message: %s";
   @VisibleForTesting
   private static final String LOG_STATUS_CURRENT = "CURRENT";
   @VisibleForTesting
   private static final String LOG_STATUS_ACTIVE = "ACTIVE";
   private final ConnectionBodyguard connectionBodyguard;
   private final Stage.Context context;
   private final LogMinerWorkerState state;
   private final int databaseVersion;
   private final Container container;
   private final ZoneId zoneId;
   private final String configOptions;
   private final boolean continuousMine;
   private final boolean dictionaryFromRedoLogs;
   private final boolean ddlDictTracking;
   private final boolean committedDataOnly;
   private final int logminerQueryTimeout;
   private final int windowWaitTime;
   private final int windowWarmupTime;
   private final OracleCDCSourceState stageState;
   private final DateTimeFormatter dateTimeFormatter;
   private final LogListManager currentLogList;
   private final PreparedStatement queryContentStatement;
   private final BigDecimal resetLogsId;
   private boolean activeSession;
   private LocalDateTime startTime;
   private LocalDateTime endTime;
   private boolean emptyStringEqualsNull;
   private boolean listSessionLogs;
   private boolean lobsEnabled;
   private final String TABLE_COMPOUND_CRITERIA_TEMPLATE;
   private final String TABLE_CRITERIA_DELIMITER;
   private boolean alwaysSessionFromScratch;
   private boolean alwaysPreferOnlineLogs;

   private LogMinerSession(ConnectionBodyguard connectionBodyguard, Stage.Context context, LogMinerWorkerState state, int databaseVersion, Container container, ZoneId zoneId, PreparedStatement queryContentStatement, List configOptions, OracleCDCSourceState stageState, int logminerQueryTimeout, int windowWaitTime, int windowWarmupTime) throws OracleCDCUnrecoverableException {
      this.resetMode = true;
      this.listSessionLogs = false;
      this.lobsEnabled = false;
      this.TABLE_COMPOUND_CRITERIA_TEMPLATE = "(%s, %s)";
      this.TABLE_CRITERIA_DELIMITER = ", ";
      this.alwaysSessionFromScratch = true;
      this.alwaysPreferOnlineLogs = true;
      this.connectionBodyguard = connectionBodyguard;
      this.context = context;
      this.state = state;
      this.databaseVersion = databaseVersion;
      this.container = container;
      this.zoneId = zoneId;
      this.queryContentStatement = queryContentStatement;
      this.configOptions = String.join(" + ", configOptions);
      this.stageState = stageState;
      this.logminerQueryTimeout = logminerQueryTimeout;
      this.windowWaitTime = windowWaitTime;
      this.windowWarmupTime = windowWarmupTime;
      this.continuousMine = configOptions.contains("DBMS_LOGMNR.CONTINUOUS_MINE");
      this.dictionaryFromRedoLogs = configOptions.contains("DBMS_LOGMNR.DICT_FROM_REDO_LOGS");
      this.ddlDictTracking = configOptions.contains("DBMS_LOGMNR.DDL_DICT_TRACKING");
      this.committedDataOnly = configOptions.contains("DBMS_LOGMNR.COMMITTED_DATA_ONLY");
      this.dateTimeFormatter = (new DateTimeFormatterBuilder()).parseLenient().appendPattern("dd-MM-yyyy HH:mm:ss").toFormatter();
      this.currentLogList = new LogListManager();
      this.resetLogsId = this.queryCurrentResetLogsId();
   }

   public boolean start(LocalDateTime start, LocalDateTime end) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      if (!this.context.isStopped() && !this.state.isShutdownRequested()) {
         boolean startSuccessful = false;
         LOG.info("Starting LogMiner session for mining window: ({}, {}).", start, end);
         LOG.info("Setting up LogMiner session for mining window: ({}, {}).", start, end);
         OracleCDCConstants.RetryPolicy policy = OracleCDCConstants.RetryPolicy.START_LOGMINER_SESSION;

         for(int iteration = 0; (long)iteration < policy.getBackoffRetries() && !startSuccessful && !this.context.isStopped() && !this.state.isShutdownRequested(); ++iteration) {
            if (iteration > 0) {
               long sleepTime = policy.time((long)iteration);

               try {
                  LOG.debug("Setting up LogMiner session... Waiting {} milliseconds before retry {} out of {}", new Object[]{sleepTime, iteration, policy.getBackoffRetries() - 1L});
                  Thread.sleep(sleepTime);
                  if (this.context.isStopped() || this.state.isShutdownRequested()) {
                     LOG.info("Shutdown in progress. Ignoring LogMiner window retry start...");
                     return false;
                  }
               } catch (InterruptedException var11) {
                  Thread.currentThread().interrupt();
               }
            }

            boolean canFail = (long)iteration == policy.getBackoffRetries() - 1L;
            LogMinerSessionSetup logMinerSessionSetup = null;

            try {
               LOG.debug("Setting up LogMiner session for mining window: ({}, {})... Try {} out of {}", new Object[]{this.startTime, this.endTime, iteration, policy.getBackoffRetries() - 1L});
               logMinerSessionSetup = this.setup(start, end);
               if (logMinerSessionSetup != null && logMinerSessionSetup.isSuccessful()) {
                  LOG.debug("Starting LogMiner session for mining window: ({}, {}).", this.startTime, this.endTime);
                  startSuccessful = this.startLogMinerSession(logMinerSessionSetup, canFail);
               }
            } catch (OracleCDCUnrecoverableException var9) {
               this.activeSession = false;
               startSuccessful = false;
               throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{String.format("Action: %s - Message: %s", "Setup & Start", var9)}));
            } catch (OracleCDCRecoverableException var10) {
               if (logMinerSessionSetup != null) {
                  logMinerSessionSetup.setSuccessful(false);
               }

               if (LOG.isDebugEnabled()) {
                  this.printCurrentLogs();
                  this.printMatchedCurrentLogs();
               }

               LOG.warn("Failed to setup LogMiner session...", var10);
               if (canFail) {
                  this.activeSession = false;
                  startSuccessful = false;
                  throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{String.format("Action: %s - Message: %s", "Setup & Start", var10)}));
               }
            }
         }

         return true;
      } else {
         LOG.info("Shutdown in progress. Ignoring LogMiner window start...");
         return false;
      }
   }

   private boolean startLogMinerSession(LogMinerSessionSetup logMinerSessionSetup, boolean canFail) throws OracleCDCRecoverableException {
      boolean startSuccessful = false;
      String command = Utils.format("BEGIN DBMS_LOGMNR.START_LOGMNR(   {}   {}   OPTIONS => {} ); END;", new Object[]{logMinerSessionSetup.getSessionStart(), logMinerSessionSetup.getSessionEnd(), this.configOptions});

      try {
         Statement statement = this.summonConnection().createStatement();

         try {
            statement.execute(command);
            if (this.windowWarmupTime > 0) {
               try {
                  Thread.sleep((long)this.windowWarmupTime);
               } catch (InterruptedException var9) {
                  Thread.currentThread().interrupt();
               }
            }

            this.activeSession = true;
            startSuccessful = true;
            this.stageState.getCurrentOperationArchivingNecessary().set("Not necessary");
         } catch (Throwable var10) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var8) {
                  var10.addSuppressed(var8);
               }
            }

            throw var10;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var11) {
         if (LOG.isDebugEnabled()) {
            this.printCurrentLogs();
            this.printMatchedCurrentLogs();
         }

         LOG.warn("Failed to start LogMiner session...", var11);
         if (!this.continuousMine && !this.dictionaryFromRedoLogs) {
            this.currentLogList.clear();
         }

         int boundedCurrentLogs = this.getAllBoundedCurrentLogs();
         if (boundedCurrentLogs > 0) {
            LOG.error("There are {} CURRENT & ACTIVE redo logs with ending date", boundedCurrentLogs);
            LOG.error("This can happen when you cluster entered into failover scenarios");
            LOG.error("To continue processing records, you need to archive current existing logs");
            LOG.error("Ask your DBA t o run, for instance: alter system archive log current");
            this.stageState.getCurrentOperationArchivingNecessary().set("Required");
         }

         if (canFail) {
            this.activeSession = false;
            startSuccessful = false;
            throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{String.format("Action: %s - Message: %s - SQL State: %s - Vendor Code: %s", "Start", var11.getMessage(), var11.getSQLState(), var11.getErrorCode())}));
         }
      }

      return startSuccessful;
   }

   private String redoLogListToCondition(Iterator<RedoLog> redoLogListIterator) {
      List conditions = new ArrayList();
      redoLogListIterator.forEachRemaining((redoLog) -> {
         conditions.add(String.format("(%s, %s)", redoLog.getSequence().toPlainString(), redoLog.getThread().toPlainString()));
      });
      return String.join(", ", conditions);
   }

   public void reset() {
      if (this.currentLogList != null) {
         this.currentLogList.clear();
      }

      try {
         Statement statement = this.summonConnection().createStatement();

         try {
            statement.execute("BEGIN DBMS_LOGMNR.END_LOGMNR; END;");
         } catch (Throwable var5) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (Throwable var6) {
      }

   }

   private LogMinerSessionSetup setup(LocalDateTime start, LocalDateTime end) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      LogMinerSessionSetup logMinerSessionSetup = new LogMinerSessionSetup();
      logMinerSessionSetup.setSuccessful(false);
      Preconditions.checkNotNull(start);
      Preconditions.checkNotNull(end);
      logMinerSessionSetup.setSuccessful(true);
      this.startTime = start;
      this.endTime = end;
      String sessionStart = Utils.format("STARTTIME => TO_DATE('{}', 'DD-MM-YYYY HH24:MI:SS'),", new Object[]{start.format(this.dateTimeFormatter)});
      String sessionEnd = Utils.format("ENDTIME => TO_DATE('{}', 'DD-MM-YYYY HH24:MI:SS'),", new Object[]{end.format(this.dateTimeFormatter)});
      logMinerSessionSetup.setSessionStart(sessionStart);
      logMinerSessionSetup.setSessionEnd(sessionEnd);
      if (!this.continuousMine) {
         if (!this.updateLogList(start, end)) {
            logMinerSessionSetup.setSuccessful(false);
         } else if (this.dictionaryFromRedoLogs) {
            BigDecimal firstSCN = this.adjustMiningWindowLowerLimit(start);
            BigDecimal lastSCN = this.adjustMiningWindowUpperLimit(end);
            sessionStart = Utils.format("STARTSCN => {},", new Object[]{firstSCN.toPlainString()});
            sessionEnd = Utils.format("ENDSCN => {},", new Object[]{lastSCN.toPlainString()});
            this.attachSupplementalLogInRange(start, end, firstSCN, lastSCN);
            logMinerSessionSetup.setSessionStart(sessionStart);
            logMinerSessionSetup.setSessionEnd(sessionEnd);
         } else {
            this.attachSupplementalLogInRange(start, end, null, null);
         }
      }

      return logMinerSessionSetup;
   }

   public void close() throws OracleCDCRecoverableException {
      if (this.activeSession) {
         this.activeSession = false;
         LOG.info("Explicitly closing current LogMiner session.");

         try {
            boolean isClosed = false;
            if (this.connectionBodyguard != null && this.connectionBodyguard.summonSession() != null) {
               try {
                  isClosed = this.summonConnection().isClosed();
               } catch (SQLException var13) {
                  isClosed = true;
               }
            } else {
               isClosed = true;
            }

            if (this.summonConnection() != null && !isClosed) {
               try {
                  Statement statement = this.summonConnection().createStatement();

                  try {
                     statement.execute("BEGIN DBMS_LOGMNR.END_LOGMNR; END;");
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
               } catch (SQLRecoverableException var15) {
                  LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_ON_CLOSE_MESSAGE.getMessage(), var15);
               } catch (SQLException var16) {
                  LOG.error("Could not close LogMiner session", var16);
                  throw new OracleCDCRecoverableException(var16);
               }
            }
         } finally {
            this.currentLogList.clear();
         }
      }

   }

   public LogMinerResultSetWrapper queryContent(LocalDateTime startTime, LocalDateTime endTime, int fetchSize) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      if (!this.activeSession) {
         throw new OracleCDCRecoverableException(new SQLException("No LogMiner session started"));
      } else if (this.committedDataOnly) {
         throw new OracleCDCUnrecoverableException(new SQLException("Operation only supported when COMMITED_DATA_ONLY is not enabled."));
      } else {
         try {
            this.queryContentStatement.setString(1, startTime.format(this.dateTimeFormatter));
            this.queryContentStatement.setString(2, endTime.format(this.dateTimeFormatter));
            this.queryContentStatement.setFetchSize(fetchSize);
            this.queryContentStatement.setQueryTimeout(this.logminerQueryTimeout);
            return new LogMinerResultSetWrapper(this.queryContentStatement.executeQuery(), this.databaseVersion, this.container);
         } catch (SQLException var5) {
            throw new OracleCDCRecoverableException(var5);
         }
      }
   }

   public LogMinerResultSetWrapper queryContent(LocalDateTime startTime, LocalDateTime endTime, BigDecimal lastCommitSCN, int lastSequence, int fetchSize) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      if (!this.activeSession) {
         throw new OracleCDCRecoverableException(new SQLException("No LogMiner session started"));
      } else if (!this.committedDataOnly) {
         throw new OracleCDCUnrecoverableException(new SQLException("Operation only supported when COMMITED_DATA_ONLY is enabled."));
      } else {
         try {
            this.queryContentStatement.setString(1, startTime.format(this.dateTimeFormatter));
            this.queryContentStatement.setString(2, endTime.format(this.dateTimeFormatter));
            this.queryContentStatement.setBigDecimal(3, lastCommitSCN);
            this.queryContentStatement.setInt(4, lastSequence);
            this.queryContentStatement.setBigDecimal(5, lastCommitSCN);
            if (this.ddlDictTracking) {
               this.queryContentStatement.setBigDecimal(6, lastCommitSCN);
            }

            this.queryContentStatement.setFetchSize(fetchSize);
            this.queryContentStatement.setQueryTimeout(this.logminerQueryTimeout);
            return new LogMinerResultSetWrapper(this.queryContentStatement.executeQuery(), this.databaseVersion, this.container);
         } catch (SQLException var7) {
            throw new OracleCDCRecoverableException(var7);
         }
      }
   }

   public boolean isSessionIntegrityGuaranteed() throws OracleCDCRecoverableException {
      if (this.continuousMine) {
         return true;
      } else {
         List<RedoLog> updatedOnlineLogs = this.getOnlineLogs();
         Iterator iterator = this.currentLogList.iterator();

         while(iterator.hasNext()) {
            RedoLog currentLog = (RedoLog)iterator.next();
            if (currentLog.isOnlineLog()) {
               Optional updatedLog = updatedOnlineLogs.stream().filter((log) -> {
                  return log.getGroup().equals(currentLog.getGroup());
               }).findFirst();
               if (!updatedLog.isPresent()) {
                  LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_09, new Object[]{currentLog.getGroup()}));
                  throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_09, new Object[]{currentLog.getGroup()}));
               }

               if (!currentLog.getSequence().equals(((RedoLog)updatedLog.get()).getSequence())) {
                  LOG.debug("Sequence number for {} has changed from {} to {}.", new Object[]{currentLog.getPath(), currentLog.getSequence(), ((RedoLog)updatedLog.get()).getSequence()});
                  return false;
               }
            }
         }

         return true;
      }
   }

   public boolean preloadDictionary(LocalDateTime dt) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      LOG.info("Loading LogMiner dictionary for timestamp {}.", dt);
      List logList = this.findDictionary(dt);
      if (this.continuousMine) {
         BigDecimal start = ((RedoLog)logList.get(0)).getFirstChange();
         String sessionStart = Utils.format("STARTSCN => {},", new Object[]{start.toPlainString()});
         String sessionEnd = Utils.format("ENDTIME => TO_DATE('{}', 'DD-MM-YYYY HH24:MI:SS'),", new Object[]{dt.format(this.dateTimeFormatter)});
         String command = Utils.format("BEGIN DBMS_LOGMNR.START_LOGMNR(   {}   {}   OPTIONS => {} ); END;", new Object[]{sessionStart, sessionEnd, this.configOptions});

         try {
            Statement statement = this.getConnection().createStatement();

            try {
               statement.execute(command);
               if (this.windowWarmupTime > 0) {
                  try {
                     Thread.sleep((long)this.windowWarmupTime);
                  } catch (InterruptedException var11) {
                     Thread.currentThread().interrupt();
                  }
               }
            } catch (Throwable var12) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var10) {
                     var12.addSuppressed(var10);
                  }
               }

               throw var12;
            }

            if (statement != null) {
               statement.close();
            }

            return true;
         } catch (SQLException var13) {
            String errorInformation = String.format("Action: %s - Message: %s - SQL State: %s - Vendor Code: %s", "Load dictionary", var13.getMessage(), var13.getSQLState(), var13.getErrorCode());
            LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, var13, new Object[]{errorInformation}));
            throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{errorInformation}));
         }
      } else {
         LocalDateTime start = ((RedoLog)logList.get(logList.size() - 1)).getNextTime();
         return this.updateLogList(start, dt);
      }
   }

   public LocalDateTime getLocalDateTimeForSCN(BigDecimal scn, int attempts) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      boolean var37 = false;

      LocalDateTime result;
      try {
         label465: {
            var37 = true;
            LOG.debug("Using LogMiner to find timestamp for SCN = {}", scn);
            ArrayList logList = new ArrayList();
            boolean success = false;

            while(!success && attempts > 0) {
               LOG.debug("Attempting to find logs covering SCN = {}", scn);
               success = this.findLogs(scn, logList);
               --attempts;
               if (!success) {
                  LOG.debug("Failed, detected transient state in required redo log. Sleep and retry...");

                  try {
                     Thread.sleep(2000L);
                  } catch (InterruptedException var45) {
                     Thread.currentThread().interrupt();
                  }
               }
            }

            if (success && !logList.isEmpty()) {
               logList.sort(Comparator.comparing(RedoLog::getNextChange));
               BigDecimal lastSCN = ((RedoLog)logList.get(logList.size() - 1)).getNextChange();
               Iterator var7 = logList.iterator();

               while(true) {
                  RedoLog log;
                  String cmd;
                  do {
                     if (!var7.hasNext()) {
                        String sessionStart;
                        try {
                           Statement statement = this.getConnection().createStatement();

                           try {
                              sessionStart = Utils.format("STARTSCN => {},", new Object[]{scn.toPlainString()});
                              cmd = Utils.format("ENDSCN => {},", new Object[]{lastSCN.toPlainString()});
                              String command = Utils.format("BEGIN DBMS_LOGMNR.START_LOGMNR(   {}   {}   OPTIONS => {} ); END;", new Object[]{sessionStart, cmd, "DBMS_LOGMNR.DICT_FROM_ONLINE_CATALOG"});
                              statement.execute(command);
                              if (this.windowWarmupTime > 0) {
                                 try {
                                    Thread.sleep((long)this.windowWarmupTime);
                                 } catch (InterruptedException var43) {
                                    Thread.currentThread().interrupt();
                                 }
                              }

                              this.activeSession = true;
                           } catch (Throwable var52) {
                              if (statement != null) {
                                 try {
                                    statement.close();
                                 } catch (Throwable var41) {
                                    var52.addSuppressed(var41);
                                 }
                              }

                              throw var52;
                           }

                           if (statement != null) {
                              statement.close();
                           }
                        } catch (SQLException var53) {
                           sessionStart = String.format("Action: %s - Message: %s - SQL State: %s - Vendor Code: %s", "Get local date & time for SCN", var53.getMessage(), var53.getSQLState(), var53.getErrorCode());
                           LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, var53, new Object[]{sessionStart}));
                           throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{sessionStart}));
                        }

                        try {
                           PreparedStatement statement = this.getConnection().prepareStatement(SELECT_TIMESTAMP_FOR_SCN);

                           try {
                              statement.setBigDecimal(1, scn);
                              statement.setMaxRows(1);
                              ResultSet rs = statement.executeQuery();

                              try {
                                 if (!rs.next()) {
                                    LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_05, new Object[]{scn.toPlainString()}));
                                    throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_05, new Object[]{scn.toPlainString()}));
                                 }

                                 result = OracleCDCHelper.toLocalDateTime(rs.getString("TIMESTAMP"));
                              } catch (Throwable var54) {
                                 if (rs != null) {
                                    try {
                                       rs.close();
                                    } catch (Throwable var40) {
                                       var54.addSuppressed(var40);
                                    }
                                 }

                                 throw var54;
                              }

                              if (rs != null) {
                                 rs.close();
                              }
                           } catch (Throwable var55) {
                              if (statement != null) {
                                 try {
                                    statement.close();
                                 } catch (Throwable var39) {
                                    var55.addSuppressed(var39);
                                 }
                              }

                              throw var55;
                           }

                           if (statement != null) {
                              statement.close();
                              var37 = false;
                           } else {
                              var37 = false;
                           }
                           break label465;
                        } catch (SQLException var56) {
                           LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, var56, new Object[]{var56.getMessage()}));
                           throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, new Object[]{var56}));
                        }
                     }

                     log = (RedoLog)var7.next();
                  } while(!this.continuousMine && this.currentLogList.contains(log));

                  cmd = this.currentLogList.isEmpty() ? "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.NEW); END;" : "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.ADDFILE); END;";

                  try {
                     CallableStatement statement = this.getConnection().prepareCall(cmd);

                     try {
                        LOG.debug("Adding temporal redo log: {}", log);
                        statement.setString(1, log.getPath());
                        statement.execute();
                        this.currentLogList.add(log);
                     } catch (Throwable var50) {
                        if (statement != null) {
                           try {
                              statement.close();
                           } catch (Throwable var44) {
                              var50.addSuppressed(var44);
                           }
                        }

                        throw var50;
                     }

                     if (statement != null) {
                        statement.close();
                     }
                  } catch (SQLException var51) {
                     LOG.warn("Could not add temporal redo log file to LogMiner: {}", log, var51);
                  }
               }
            }

            LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_04, new Object[]{scn.toPlainString(), this.resetLogsId.toPlainString(), success, logList}));
            throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_04, new Object[]{scn.toPlainString(), this.resetLogsId.toPlainString(), success, logList}));
         }
      } finally {
         if (var37) {
            this.currentLogList.clear();
            this.activeSession = false;

            try {
               Statement statement = this.getConnection().createStatement();

               try {
                  statement.execute("BEGIN DBMS_LOGMNR.END_LOGMNR; END;");
               } catch (Throwable var46) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var38) {
                        var46.addSuppressed(var38);
                     }
                  }

                  throw var46;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (SQLException var47) {
               LOG.warn("Could not close temporal LogMiner session.", var47);
            }

         }
      }

      this.currentLogList.clear();
      this.activeSession = false;

      try {
         Statement statement = this.getConnection().createStatement();

         try {
            statement.execute("BEGIN DBMS_LOGMNR.END_LOGMNR; END;");
         } catch (Throwable var48) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var42) {
                  var48.addSuppressed(var42);
               }
            }

            throw var48;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var49) {
         LOG.warn("Could not close temporal LogMiner session.", var49);
      }

      return result;
   }

   public LocalDateTime getStartTime() {
      return this.startTime;
   }

   public LocalDateTime getEndTime() {
      return this.endTime;
   }

   private boolean updateLogList(LocalDateTime startTime, LocalDateTime endTime) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      LocalDateTime start = startTime.truncatedTo(ChronoUnit.SECONDS);
      LocalDateTime end = endTime.truncatedTo(ChronoUnit.SECONDS);
      LOG.debug("Update redo log list for interval: ({}, {}).", start, end);
      List<RedoLog> newLogList = new ArrayList();
      if (this.dictionaryFromRedoLogs) {
         List dictionary = this.findDictionary(start);
         if (this.ddlDictTracking) {
            start = ((RedoLog)dictionary.get(0)).getFirstTime();
            LocalDateTime dictEnd = ((RedoLog)dictionary.get(dictionary.size() - 1)).getNextTime();
            if (end.isBefore(dictEnd)) {
               end = dictEnd;
            }
         } else {
            newLogList.addAll(dictionary);
         }
      }

      if (!this.findLogs(start, end, newLogList)) {
         return false;
      } else {
         newLogList.sort(Comparator.comparing(RedoLog::getFirstTime));
         if (!newLogList.isEmpty() && ((RedoLog)newLogList.get(0)).getFirstTime().compareTo(start) <= 0) {
            Set current = this.currentLogList.toSetOfPaths();
            Set next = (Set)newLogList.stream().map(RedoLog::getPath).collect(Collectors.toSet());
            Iterator iterator = this.currentLogList.iterator();

            while(true) {
               RedoLog log;
               do {
                  if (!iterator.hasNext()) {
                     this.currentLogList.clear();
                     Iterator var23 = newLogList.iterator();

                     while(true) {
                        while(var23.hasNext()) {
                           log = (RedoLog)var23.next();
                           if (current.contains(log.getPath()) && log.isArchived()) {
                              this.currentLogList.add(log);
                              LOG.debug("Keeping redo log: {}", log);
                           } else {
                              String cmd = this.currentLogList.isEmpty() && current.isEmpty() ? "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.NEW); END;" : "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.ADDFILE); END;";

                              try {
                                 CallableStatement statement = this.getConnection().prepareCall(cmd);

                                 try {
                                    LOG.debug("Add redo log: {}", log);
                                    statement.setString(1, log.getPath());
                                    statement.execute();
                                    this.currentLogList.add(log);
                                 } catch (Throwable var17) {
                                    if (statement != null) {
                                       try {
                                          statement.close();
                                       } catch (Throwable var15) {
                                          var17.addSuppressed(var15);
                                       }
                                    }

                                    throw var17;
                                 }

                                 if (statement != null) {
                                    statement.close();
                                 }
                              } catch (SQLException var18) {
                                 LOG.warn("Could not add redo log file to LogMiner: {}", log, var18);
                              }
                           }
                        }

                        return true;
                     }
                  }

                  log = (RedoLog)iterator.next();
               } while(next.contains(log.getPath()) && log.isArchived());

               try {
                  CallableStatement statement = this.getConnection().prepareCall("BEGIN DBMS_LOGMNR.REMOVE_LOGFILE(?); END;");

                  try {
                     LOG.debug("Remove redo log: {}", log);
                     statement.setString(1, log.getPath());
                     statement.execute();
                  } catch (Throwable var19) {
                     if (statement != null) {
                        try {
                           statement.close();
                        } catch (Throwable var16) {
                           var19.addSuppressed(var16);
                        }
                     }

                     throw var19;
                  }

                  if (statement != null) {
                     statement.close();
                  }
               } catch (SQLException var20) {
                  LOG.warn("Could not remove redo log {}", log, var20);
               }
            }
         } else {
            LOG.warn("Update log list ({}, {}): logs found: {}", new Object[]{start, end, newLogList});
            LOG.warn(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_00, new Object[]{start, end}));
            throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_00, new Object[]{start, end}));
         }
      }
   }

   private List findDictionary(LocalDateTime start) throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
      List result = new ArrayList();
      String query = " SELECT NAME, NULL GROUP#, THREAD#, SEQUENCE#, FIRST_TIME, NEXT_TIME, FIRST_CHANGE#, NEXT_CHANGE#,     DICTIONARY_BEGIN, DICTIONARY_END, STATUS, 'NO' AS ONLINE_LOG, 'YES' AS ARCHIVED  FROM V$ARCHIVED_LOG  WHERE DICTIONARY_END = 'YES' AND STATUS = 'A' AND STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND        FIRST_CHANGE# = (SELECT MAX(FIRST_CHANGE#) FROM V$ARCHIVED_LOG WHERE STATUS = 'A' AND                         STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND DICTIONARY_END = 'YES' AND                         FIRST_TIME <= :time) ".replace(":time", this.dateTimeToString(start)).replace(":resetLogsId", this.resetLogsId.toPlainString());

      RedoLog dictionaryEnd;
      CallableStatement statement;
      ResultSet rs;
      try {
         statement = this.getConnection().prepareCall(query);

         try {
            rs = statement.executeQuery();

            try {
               if (!rs.next()) {
                  LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_01, new Object[]{start}));
                  throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_01, new Object[]{start}));
               }

               dictionaryEnd = new RedoLog(this.zoneId, rs.getString(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4), (LocalDateTime)rs.getObject(5, LocalDateTime.class), (LocalDateTime)rs.getObject(6, LocalDateTime.class), rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBoolean(9), rs.getBoolean(10), rs.getString(11), rs.getBoolean(12), rs.getBoolean(13));
            } catch (Throwable var16) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var12) {
                     var16.addSuppressed(var12);
                  }
               }

               throw var16;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var17) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var11) {
                  var17.addSuppressed(var11);
               }
            }

            throw var17;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var18) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, var18, new Object[]{var18.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, new Object[]{var18}));
      }

      query = " SELECT NAME, NULL GROUP#, THREAD#, SEQUENCE#, FIRST_TIME, NEXT_TIME, FIRST_CHANGE#, NEXT_CHANGE#,     DICTIONARY_BEGIN, DICTIONARY_END, STATUS, 'NO' AS ONLINE_LOG, 'YES' AS ARCHIVED  FROM V$ARCHIVED_LOG  WHERE FIRST_CHANGE# >= (SELECT MAX(FIRST_CHANGE#) FROM V$ARCHIVED_LOG WHERE STATUS = 'A' AND                          STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND DICTIONARY_BEGIN = 'YES' AND                          FIRST_CHANGE# <= :scn AND THREAD# = :thread) AND     FIRST_CHANGE# <= :scn AND STATUS = 'A' AND STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND     THREAD# = :thread  ORDER BY FIRST_CHANGE# ".replace(":scn", dictionaryEnd.getFirstChange().toPlainString()).replace(":thread", dictionaryEnd.getThread().toPlainString()).replace(":resetLogsId", this.resetLogsId.toPlainString());

      try {
         statement = this.getConnection().prepareCall(query);

         try {
            rs = statement.executeQuery();

            try {
               while(rs.next()) {
                  RedoLog log = new RedoLog(this.zoneId, rs.getString(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4), (LocalDateTime)rs.getObject(5, LocalDateTime.class), (LocalDateTime)rs.getObject(6, LocalDateTime.class), rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBoolean(9), rs.getBoolean(10), rs.getString(11), rs.getBoolean(12), rs.getBoolean(13));
                  result.add(log);
               }
            } catch (Throwable var13) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var10) {
                     var13.addSuppressed(var10);
                  }
               }

               throw var13;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var14) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var9) {
                  var14.addSuppressed(var9);
               }
            }

            throw var14;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var15) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, var15, new Object[]{var15.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, new Object[]{var15}));
      }

      if (result.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_01, new Object[]{start}));
         throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_01, new Object[]{start}));
      } else {
         return result;
      }
   }

   private boolean findLogs(LocalDateTime start, LocalDateTime end, List dest) throws OracleCDCRecoverableException {
      List src = new ArrayList();
      String query = SELECT_REDO_LOGS_QUERY_RANGE_TIME.replace(":first", this.dateTimeToString(start)).replace(":next", this.dateTimeToString(end)).replace(":resetLogsId", this.resetLogsId.toPlainString());

      try {
         PreparedStatement statement = this.summonConnection().prepareCall(query);

         try {
            ResultSet rs = statement.executeQuery();

            try {
               while(rs.next()) {
                  RedoLog log = new RedoLog(this.zoneId, rs.getString(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4), OracleCDCHelper.toLocalDateTime(rs.getString(5)), OracleCDCHelper.toLocalDateTime(rs.getString(6)), rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBoolean(9), rs.getBoolean(10), rs.getString(11), rs.getBoolean(12), rs.getBoolean(13));
                  src.add(log);
               }
            } catch (Throwable var12) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }
               }

               throw var12;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var13) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var10) {
                  var13.addSuppressed(var10);
               }
            }

            throw var13;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var14) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, var14, new Object[]{var14.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, new Object[]{var14}));
      }

      return this.selectLogs(start, end, src, dest);
   }

   private boolean findLogs(BigDecimal scn, List dest) throws OracleCDCRecoverableException {
      List src = new ArrayList();
      String query = " SELECT NAME, NULL GROUP#, THREAD#, SEQUENCE#, FIRST_TIME, NEXT_TIME, FIRST_CHANGE#, NEXT_CHANGE#,     DICTIONARY_BEGIN, DICTIONARY_END, STATUS, 'NO' AS ONLINE_LOG, 'YES' AS ARCHIVED  FROM V$ARCHIVED_LOG  WHERE STATUS = 'A' AND STANDBY_DEST = 'NO' AND RESETLOGS_ID = :resetLogsId AND      FIRST_CHANGE# <= :scn AND NEXT_CHANGE# >= :scn  UNION  SELECT C.MEMBER, A.GROUP#, A.THREAD#, A.SEQUENCE#, A.FIRST_TIME,      (CASE WHEN A.STATUS = 'CURRENT' THEN SYSTIMESTAMP ELSE A.NEXT_TIME END) NEXT_TIME,      A.FIRST_CHANGE#, (CASE WHEN A.STATUS = 'CURRENT' THEN B.CURRENT_SCN ELSE A.NEXT_CHANGE# END) NEXT_CHANGE#,      'NO' AS DICTIONARY_BEGIN, 'NO' AS DICTIONARY_END, A.STATUS, 'YES' AS ONLINE_LOG, A.ARCHIVED  FROM V$LOG A, V$DATABASE B,      (SELECT GROUP#, MEMBER, ROW_NUMBER() OVER (PARTITION BY GROUP# ORDER BY GROUP#) AS ROWNO       FROM V$LOGFILE WHERE TYPE = 'ONLINE') C  WHERE A.GROUP# = C.GROUP# AND A.MEMBERS = C.ROWNO".replace(":scn", scn.toPlainString()).replace(":resetLogsId", this.resetLogsId.toPlainString());

      try {
         PreparedStatement statement = this.summonConnection().prepareCall(query);

         try {
            ResultSet rs = statement.executeQuery();

            try {
               while(rs.next()) {
                  RedoLog log = new RedoLog(this.zoneId, rs.getString(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4), (LocalDateTime)rs.getObject(5, LocalDateTime.class), (LocalDateTime)rs.getObject(6, LocalDateTime.class), rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBoolean(9), rs.getBoolean(10), rs.getString(11), rs.getBoolean(12), rs.getBoolean(13));
                  src.add(log);
               }
            } catch (Throwable var11) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var12) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var9) {
                  var12.addSuppressed(var9);
               }
            }

            throw var12;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var13) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, var13, new Object[]{var13.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, new Object[]{var13}));
      }

      return this.selectLogs(scn, src, dest);
   }

   private List getOnlineLogs() throws OracleCDCRecoverableException {
      List src = new ArrayList();

      try {
         PreparedStatement statement = this.summonConnection().prepareCall(" SELECT C.MEMBER, A.GROUP#, A.THREAD#, A.SEQUENCE#, A.FIRST_TIME,      (CASE WHEN A.STATUS = 'CURRENT' THEN SYSTIMESTAMP ELSE A.NEXT_TIME END) NEXT_TIME,      A.FIRST_CHANGE#, (CASE WHEN A.STATUS = 'CURRENT' THEN B.CURRENT_SCN ELSE A.NEXT_CHANGE# END) NEXT_CHANGE#,      'NO' AS DICTIONARY_BEGIN, 'NO' AS DICTIONARY_END, A.STATUS, 'YES' AS ONLINE_LOG, A.ARCHIVED  FROM V$LOG A, V$DATABASE B,      (SELECT GROUP#, MEMBER, ROW_NUMBER() OVER (PARTITION BY GROUP# ORDER BY GROUP#) AS ROWNO       FROM V$LOGFILE WHERE TYPE = 'ONLINE') C  WHERE A.GROUP# = C.GROUP# AND A.MEMBERS = C.ROWNO");

         try {
            ResultSet rs = statement.executeQuery();

            try {
               while(rs.next()) {
                  RedoLog log = new RedoLog(this.zoneId, rs.getString(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4), (LocalDateTime)rs.getObject(5, LocalDateTime.class), (LocalDateTime)rs.getObject(6, LocalDateTime.class), rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBoolean(9), rs.getBoolean(10), rs.getString(11), rs.getBoolean(12), rs.getBoolean(13));
                  src.add(log);
               }
            } catch (Throwable var8) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var9) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var6) {
                  var9.addSuppressed(var6);
               }
            }

            throw var9;
         }

         if (statement != null) {
            statement.close();
         }

         return src;
      } catch (SQLException var10) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, var10, new Object[]{var10.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_03, new Object[]{var10}));
      }
   }

   @VisibleForTesting
   boolean selectLogs(LocalDateTime startTime, LocalDateTime endTime, List src, List dest) throws OracleCDCRecoverableException {
      LocalDateTime start = startTime.truncatedTo(ChronoUnit.SECONDS);
      LocalDateTime end = endTime.truncatedTo(ChronoUnit.SECONDS);
      List onlineLogs = new ArrayList();
      List<RedoLog> selectedLogs = new ArrayList();
      Iterator var9 = src.iterator();

      while(var9.hasNext()) {
         RedoLog log = (RedoLog)var9.next();
         if (log.isOnlineLog()) {
            onlineLogs.add(log);
         } else {
            selectedLogs.add(log);
            if (LOG.isTraceEnabled()) {
               LOG.trace("Find logs ({}, {}): {}, selected", new Object[]{start, end, log});
            }
         }
      }

      if (onlineLogs.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_02, new Object[0]));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_02, new Object[0]));
      } else {
         boolean missingArchivedLog = false;
         List threads = this.getThreadsFromRedoLogs(onlineLogs);
         Map missingCurrentLog = new HashMap();
         Map needsCurrentLog = new HashMap();
         Iterator var13 = threads.iterator();

         while(var13.hasNext()) {
            BigDecimal threadNo = (BigDecimal)var13.next();
            missingCurrentLog.put(threadNo, true);
            needsCurrentLog.put(threadNo, true);
         }

         var13 = onlineLogs.iterator();

         boolean statusOK;
         while(var13.hasNext()) {
            RedoLog log = (RedoLog)var13.next();
            statusOK = log.getFirstTime().compareTo(start) <= 0 && log.getNextTime().compareTo(start) >= 0;
            boolean overlapRight = log.getFirstTime().compareTo(end) < 0 && log.getNextTime().compareTo(end) >= 0;
            boolean inclusion = log.getFirstTime().compareTo(start) > 0 && log.getNextTime().compareTo(end) < 0;
            if (!statusOK && !overlapRight && !inclusion) {
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Find logs ({}, {}): {}, discarded", new Object[]{start, end, log});
               }
            } else if (!log.isArchived()) {
               selectedLogs.add(log);
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Find logs ({}, {}): {}, selected", new Object[]{start, end, log});
               }
            } else {
               missingArchivedLog = selectedLogs.stream().noneMatch((sel) -> {
                  return sel.hasSameData(log);
               });
               if (missingArchivedLog) {
                  LOG.warn("Find logs ({}, {}): detected transient state for {}. Archiving process still in progress.", new Object[]{start, end, log});
                  break;
               }

               if (LOG.isTraceEnabled()) {
                  LOG.trace("Find logs ({}, {}): {}, discarded (picking archived copy)", new Object[]{start, end, log});
               }
            }

            if (log.getStatus().equals("CURRENT")) {
               missingCurrentLog.put(log.getThread(), false);
            } else if (log.getNextTime() != null && log.getNextTime().compareTo(end) >= 0) {
               needsCurrentLog.put(log.getThread(), false);
            }
         }

         Map instances = this.getOracleInstances();
         boolean currentLogFailure = threads.stream().anyMatch((threadNox) -> {
            return (Boolean)needsCurrentLog.get(threadNox) && (Boolean)missingCurrentLog.get(threadNox) && instances.containsKey(threadNox) && ((OracleInstance)instances.get(threadNox)).getStatus().equals(OracleInstanceStatus.OPEN.getCode());
         });
         if (currentLogFailure) {
            LOG.warn("Find logs ({}, {}): detected transient state. Current log needed but rotation still in progress.", start, end);
         }

         statusOK = !currentLogFailure && !missingArchivedLog;
         if (statusOK) {
            dest.addAll(selectedLogs);
         }

         return statusOK;
      }
   }

   @VisibleForTesting
   public Map getOracleInstances() throws OracleCDCRecoverableException {
      try {
         Jdbi jdbi = Jdbi.create(this.summonConnection());
         List instancesList = (List)jdbi.withHandle((handle) -> {
            return handle.createQuery(OracleCDCStatement.SELECT_ALL_INSTANCES.statement()).mapToBean(OracleInstance.class).list();
         });
         Map instancesMap = new HashMap();
         Iterator var4 = instancesList.iterator();

         while(var4.hasNext()) {
            OracleInstance instance = (OracleInstance)var4.next();
            instancesMap.put(instance.getThread(), instance);
         }

         return instancesMap;
      } catch (JdbiException var6) {
         throw new OracleCDCRecoverableException(var6);
      }
   }

   @VisibleForTesting
   boolean selectLogs(BigDecimal scn, List src, List dest) throws OracleCDCRecoverableException {
      List onlineLogs = new ArrayList();
      List<RedoLog> selectedLogs = new ArrayList();
      Iterator var6 = src.iterator();

      while(var6.hasNext()) {
         RedoLog log = (RedoLog)var6.next();
         if (log.isOnlineLog()) {
            onlineLogs.add(log);
         } else {
            selectedLogs.add(log);
            if (LOG.isTraceEnabled()) {
               LOG.trace("Find logs ({}): {}, selected", scn, log);
            }
         }
      }

      if (onlineLogs.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_02, new Object[0]));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_02, new Object[0]));
      } else {
         boolean missingArchivedLog = false;
         List threads = this.getThreadsFromRedoLogs(onlineLogs);
         Map missingCurrentLog = new HashMap();
         Map needsCurrentLog = new HashMap();
         Iterator var10 = threads.iterator();

         while(var10.hasNext()) {
            BigDecimal threadNo = (BigDecimal)var10.next();
            missingCurrentLog.put(threadNo, true);
            needsCurrentLog.put(threadNo, true);
         }

         var10 = onlineLogs.iterator();

         boolean statusOK;
         while(var10.hasNext()) {
            RedoLog log = (RedoLog)var10.next();
            statusOK = log.getFirstChange().compareTo(scn) <= 0;
            boolean rightCondition = log.getNextChange().compareTo(scn) >= 0;
            if (statusOK && rightCondition) {
               if (!log.isArchived()) {
                  selectedLogs.add(log);
                  if (LOG.isTraceEnabled()) {
                     LOG.trace("Find logs ({}): {}, selected", scn, log);
                  }
               } else {
                  missingArchivedLog = selectedLogs.stream().noneMatch((sel) -> {
                     return sel.hasSameData(log);
                  });
                  if (missingArchivedLog) {
                     LOG.warn("Find logs ({}): detected transient state for {}. Archiving process still in progress.", scn, log);
                     break;
                  }

                  if (LOG.isTraceEnabled()) {
                     LOG.trace("Find logs ({}): {}, discarded (picking archived copy)", scn, log);
                  }
               }
            } else if (LOG.isTraceEnabled()) {
               LOG.trace("Find logs ({}): {}, discarded", scn, log);
            }

            if (log.getStatus().equals("CURRENT")) {
               missingCurrentLog.put(log.getThread(), false);
            } else if (log.getNextChange().compareTo(scn) > 0) {
               needsCurrentLog.put(log.getThread(), false);
            }
         }

         Map instances = this.getOracleInstances();
         boolean currentLogFailure = threads.stream().anyMatch((threadNox) -> {
            return (Boolean)needsCurrentLog.get(threadNox) && (Boolean)missingCurrentLog.get(threadNox) && instances.containsKey(threadNox) && ((OracleInstance)instances.get(threadNox)).getStatus().equals(OracleInstanceStatus.OPEN.getCode());
         });
         if (currentLogFailure) {
            LOG.warn("Find logs ({}): detected transient state. Current log needed but rotation still in progress.", scn);
         }

         statusOK = !currentLogFailure && !missingArchivedLog;
         if (statusOK) {
            dest.addAll(selectedLogs);
         }

         return statusOK;
      }
   }

   private BigDecimal adjustMiningWindowLowerLimit(LocalDateTime startTime) throws OracleCDCRecoverableException {
      LocalDateTime start = startTime.truncatedTo(ChronoUnit.SECONDS);
      List threads = this.currentLogList.getThreadsFromRedoLogs();
      RedoLogBound selected = null;
      selected = this.currentLogList.findClosestLowerBound(start);
      if (selected == null) {
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_07, new Object[]{startTime}));
      } else {
         return selected.getScn();
      }
   }

   private BigDecimal adjustMiningWindowUpperLimit(LocalDateTime endTime) throws OracleCDCRecoverableException {
      List threads = this.currentLogList.getThreadsFromRedoLogs();
      RedoLogBound selected = null;
      selected = this.currentLogList.findClosestUpperBound(endTime);
      if (selected == null) {
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_08, new Object[]{endTime}));
      } else {
         return selected.getScn();
      }
   }

   private BigDecimal queryCurrentResetLogsId() throws OracleCDCUnrecoverableException {
      try {
         PreparedStatement statement = this.summonConnection().prepareCall("SELECT RESETLOGS_ID FROM V$DATABASE_INCARNATION WHERE STATUS = 'CURRENT'");

         BigDecimal resetlogsId;
         try {
            ResultSet rs = statement.executeQuery();

            try {
               if (!rs.next()) {
                  LOG.error(ErrorLogFormatter.formatError(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_10, new Object[0]));
                  throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_10, new Object[0]));
               }

               resetlogsId = rs.getBigDecimal(1);
            } catch (Throwable var8) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var9) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var6) {
                  var9.addSuppressed(var6);
               }
            }

            throw var9;
         }

         if (statement != null) {
            statement.close();
         }

         return resetlogsId;
      } catch (SQLException var10) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_11, var10, new Object[]{var10.getMessage()}));
         throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_11, new Object[]{var10.getMessage()}));
      }
   }

   private void attachSupplementalLogInRange(LocalDateTime firstDateTime, LocalDateTime nextDateTime, BigDecimal firstScn, BigDecimal nextScn) throws OracleCDCRecoverableException {
      if (firstScn != null && nextScn != null) {
         this.attachSupplementalLog(LogMinerSession.MiningStyle.SystemChangeNumber, firstDateTime, nextDateTime, firstScn, nextScn);
      }

      this.attachSupplementalLog(LogMinerSession.MiningStyle.DateTime, firstDateTime, nextDateTime, firstScn, nextScn);
   }

   private void attachSupplementalLog(MiningStyle miningStyle, LocalDateTime firstDateTime, LocalDateTime nextDateTime, BigDecimal firstScn, BigDecimal nextScn) throws OracleCDCRecoverableException {
      List logsToAttachCandidates;
      try {
         Jdbi jdbi = Jdbi.create(this.summonConnection());
         logsToAttachCandidates = (List)jdbi.withHandle((handle) -> {
            return ((Query)((Query)((Query)handle.createQuery(miningStyle == LogMinerSession.MiningStyle.SystemChangeNumber ? OracleCDCStatement.SELECT_REDOLOGS_QUERY_RANGE_SCN.statement() : OracleCDCStatement.SELECT_REDOLOGS_QUERY_RANGE_DATETIME.statement()).bind(OracleCDCStatement.SelectRedoLogsQueryRangeScnParameters.RESET_LOG_ID.parameter(), this.resetLogsId)).bind(miningStyle == LogMinerSession.MiningStyle.SystemChangeNumber ? OracleCDCStatement.SelectRedoLogsQueryRangeScnParameters.SCN_FIRST.parameter() : OracleCDCStatement.SelectRedoLogsQueryRangeDateTimeParameters.DATE_TIME_FIRST.parameter(), miningStyle == LogMinerSession.MiningStyle.SystemChangeNumber ? firstScn : firstDateTime.format(OracleCDCHelper.JAVA_DATE_TIME_FORMATTER))).bind(miningStyle == LogMinerSession.MiningStyle.SystemChangeNumber ? OracleCDCStatement.SelectRedoLogsQueryRangeScnParameters.SCN_NEXT.parameter() : OracleCDCStatement.SelectRedoLogsQueryRangeDateTimeParameters.DATE_TIME_NEXT.parameter(), miningStyle == LogMinerSession.MiningStyle.SystemChangeNumber ? nextScn : nextDateTime.format(OracleCDCHelper.JAVA_DATE_TIME_FORMATTER))).map((resultSet, context) -> {
               return new RedoLog(this.zoneId, resultSet.getString(1), resultSet.getBigDecimal(2), resultSet.getBigDecimal(3), resultSet.getBigDecimal(4), OracleCDCHelper.toLocalDateTime(resultSet.getString(5)), OracleCDCHelper.toLocalDateTime(resultSet.getString(6)), resultSet.getBigDecimal(7), resultSet.getBigDecimal(8), resultSet.getBoolean(9), resultSet.getBoolean(10), resultSet.getString(11), resultSet.getBoolean(12), resultSet.getBoolean(13));
            }).list();
         });
      } catch (JdbiException var21) {
         throw new OracleCDCRecoverableException(var21);
      }

      Iterator currentLogListIterator;
      RedoLog logCandidate;
      if (LOG.isTraceEnabled()) {
         String signal = "LogMiner Log List Status";
         String message = "\n\t{} - {}: {} - {} - {} - {} - {}";
         LOG.trace("\n{}", signal);
         currentLogListIterator = this.currentLogList.iterator();

         while(currentLogListIterator.hasNext()) {
            logCandidate = (RedoLog)currentLogListIterator.next();
            LOG.trace(message, new Object[]{signal, "Current..", logCandidate.getThread().toPlainString(), logCandidate.getSequence().toPlainString(), logCandidate.getPath(), logCandidate.isOnlineLog(), logCandidate.getStatus()});
         }

         Iterator var32 = logsToAttachCandidates.iterator();

         while(var32.hasNext()) {
            RedoLog logToAttachCandidate = (RedoLog)var32.next();
            LOG.trace(message, new Object[]{signal, "Candidate", logToAttachCandidate.getThread().toPlainString(), logToAttachCandidate.getSequence().toPlainString(), logToAttachCandidate.getPath(), logToAttachCandidate.isOnlineLog(), logToAttachCandidate.getStatus()});
         }
      }

      boolean abortSetup = false;
      Set currentLogPathList = this.currentLogList.toSetOfPaths();
      currentLogListIterator = logsToAttachCandidates.iterator();

      while(currentLogListIterator.hasNext()) {
         logCandidate = (RedoLog)currentLogListIterator.next();
         if (!currentLogPathList.contains(logCandidate.getPath()) && logCandidate.isOnlineLog() && (logCandidate.getStatus().equals("CURRENT") || logCandidate.getStatus().equals("ACTIVE"))) {
            List logOnlineSubstituteList = this.currentLogList.findByThreadAndSequence(logCandidate.getThread(), logCandidate.getSequence());
            if (!logOnlineSubstituteList.isEmpty()) {
               boolean doBreak = false;
               Iterator var13 = logOnlineSubstituteList.iterator();

               while(var13.hasNext()) {
                  RedoLog logOnlineSubstitute = (RedoLog)var13.next();
                  if (!this.areSCNEqual(logOnlineSubstitute.getFirstChange(), logCandidate.getFirstChange()) || !this.areSCNEqual(logOnlineSubstitute.getNextChange(), logCandidate.getNextChange())) {
                     try {
                        Statement statement = this.summonConnection().createStatement();

                        try {
                           LOG.info("Aborting LogMiner setup to start a new fresh session");
                           statement.execute("BEGIN DBMS_LOGMNR.END_LOGMNR; END;");
                           abortSetup = true;
                           doBreak = true;
                        } catch (Throwable var23) {
                           if (statement != null) {
                              try {
                                 statement.close();
                              } catch (Throwable var19) {
                                 var23.addSuppressed(var19);
                              }
                           }

                           throw var23;
                        }

                        if (statement != null) {
                           statement.close();
                        }
                        break;
                     } catch (SQLException var24) {
                        LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, var24, new Object[]{var24.getCause()}));
                        throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{String.format("Action: %s - Message: %s - SQL State: %s - Vendor Code: %s", "End a damaged LogMiner session", var24.getMessage(), var24.getSQLState(), var24.getErrorCode())}));
                     }
                  }

                  LOG.debug("Transient logs scenario bypassed: < {} > <<<<<>>>>> < {} >", logOnlineSubstitute, logCandidate);
               }

               if (doBreak) {
                  break;
               }
            }
         }
      }

      String command;
      CallableStatement statement;
      if (this.resetMode && !abortSetup) {
         boolean first = true;

         for(currentLogListIterator = this.currentLogList.iterator(); currentLogListIterator.hasNext(); first = false) {
            logCandidate = (RedoLog)currentLogListIterator.next();
            command = first ? "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.NEW); END;" : "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.ADDFILE); END;";

            try {
               statement = this.summonConnection().prepareCall(command);

               try {
                  statement.setString(1, logCandidate.getPath());
                  statement.execute();
               } catch (Throwable var22) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var18) {
                        var22.addSuppressed(var18);
                     }
                  }

                  throw var22;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (SQLException var27) {
               throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{String.format("Action: %s - Message: %s - SQL State: %s - Vendor Code: %s", "Reset LogMiner session", var27.getMessage(), var27.getSQLState(), var27.getErrorCode())}));
            }
         }
      }

      if (!abortSetup) {
         currentLogPathList = this.currentLogList.toSetOfPaths();
         currentLogListIterator = logsToAttachCandidates.iterator();

         while(true) {
            while(currentLogListIterator.hasNext()) {
               logCandidate = (RedoLog)currentLogListIterator.next();
               if (!currentLogPathList.contains(logCandidate.getPath())) {
                  command = this.currentLogList.isEmpty() ? "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.NEW); END;" : "BEGIN DBMS_LOGMNR.ADD_LOGFILE(?, DBMS_LOGMNR.ADDFILE); END;";

                  try {
                     statement = this.summonConnection().prepareCall(command);

                     try {
                        statement.setString(1, logCandidate.getPath());
                        statement.execute();
                        this.currentLogList.add(logCandidate);
                        if (LOG.isDebugEnabled()) {
                           LOG.debug("Attachable (in style {}) log {} successfully attached to LogMiner session: {} - {} :: {} - {}", new Object[]{miningStyle, logCandidate.getPath(), firstDateTime.format(this.dateTimeFormatter), nextDateTime.format(this.dateTimeFormatter), firstScn != null ? firstScn.toPlainString() : "<none>", nextScn != null ? nextScn.toPlainString() : "<none>"});
                        }
                     } catch (Throwable var25) {
                        if (statement != null) {
                           try {
                              statement.close();
                           } catch (Throwable var20) {
                              var25.addSuppressed(var20);
                           }
                        }

                        throw var25;
                     }

                     if (statement != null) {
                        statement.close();
                     }
                  } catch (SQLException var26) {
                     if (var26.getErrorCode() != OracleErrorMessage.ORA_01289.getCode()) {
                        throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_19, new Object[]{String.format("Action: %s - Message: %s - SQL State: %s - Vendor Code: %s", "Attach supplemental logs to LogMiner session", var26.getMessage(), var26.getSQLState(), var26.getErrorCode())}));
                     }

                     if (LOG.isDebugEnabled()) {
                        LOG.debug("Attachable (in style {}) log {} discarded as its archived or online variant is already attached to LogMiner session: {} - {} :: {} - {}", new Object[]{miningStyle, logCandidate.getPath(), firstDateTime.format(this.dateTimeFormatter), nextDateTime.format(this.dateTimeFormatter), firstScn != null ? firstScn.toPlainString() : "<none>", nextScn != null ? nextScn.toPlainString() : "<none>"});
                     }
                  }
               } else if (LOG.isDebugEnabled()) {
                  LOG.debug("Attachable (in style {}) log {} discarded as it is already attached to LogMiner session: {} - {} :: {} - {}", new Object[]{miningStyle, logCandidate.getPath(), firstDateTime.format(this.dateTimeFormatter), nextDateTime.format(this.dateTimeFormatter), firstScn != null ? firstScn.toPlainString() : "<none>", nextScn != null ? nextScn.toPlainString() : "<none>"});
               }
            }

            return;
         }
      }
   }

   private boolean areSCNEqual(BigDecimal scnA, BigDecimal scnB) {
      BigDecimal fixedScnA = scnA == null ? new BigDecimal(-1L) : scnA;
      BigDecimal fixedScnB = scnB == null ? new BigDecimal(-1L) : scnB;
      return fixedScnA.equals(fixedScnB);
   }

   private void decideEmptyStringEqualsNull() throws OracleCDCUnrecoverableException {
      try {
         PreparedStatement statement = this.getConnection().prepareStatement("select 1 from dual where '' is null");

         try {
            ResultSet result = statement.executeQuery();

            try {
               this.emptyStringEqualsNull = result.next();
            } catch (Throwable var7) {
               if (result != null) {
                  try {
                     result.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (result != null) {
               result.close();
            }
         } catch (Throwable var8) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var5) {
                  var8.addSuppressed(var5);
               }
            }

            throw var8;
         }

         if (statement != null) {
            statement.close();
         }

      } catch (SQLException var9) {
         throw new OracleCDCUnrecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_06, new Object[]{var9.getErrorCode()}));
      }
   }

   public boolean isEmptyStringEqualsNull() {
      return this.emptyStringEqualsNull;
   }

   private List getThreadsFromRedoLogs(List<RedoLog> logs) {
      return (List)logs.stream().map(RedoLog::getThread).distinct().collect(Collectors.toList());
   }

   private String dateTimeToString(LocalDateTime dt) {
      return Utils.format("TO_DATE('{}', '{}')", new Object[]{dt.format(this.dateTimeFormatter), "DD-MM-YYYY HH24:MI:SS"});
   }

   @VisibleForTesting
   public int getAllBoundedCurrentLogs() throws OracleCDCRecoverableException {
      try {
         LOG.trace("Looking for bounded non-archived current logs...");
         Jdbi jdbi = Jdbi.create(this.getConnection());
         Optional optional = (Optional)jdbi.withHandle((handle) -> {
            return handle.createQuery(OracleCDCStatement.SELECT_ALL_BOUNDED_CURRENT_LOGS.statement()).mapTo(Integer.class).findOne();
         });
         return optional.isPresent() ? (Integer)optional.get() : 0;
      } catch (Exception var3) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_14, var3, new Object[]{var3.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_14, new Object[]{var3.getMessage(), var3}));
      }
   }

   @VisibleForTesting
   public int countAllLogMinerContents() throws OracleCDCRecoverableException {
      try {
         LOG.trace("Obtaining number of records in LogMiner Contents...");
         Jdbi jdbi = Jdbi.create(this.getConnection());
         Optional optional = (Optional)jdbi.withHandle((handle) -> {
            return handle.createQuery(OracleCDCStatement.SELECT_COUNT_LOGMINER_CONTENTS.statement()).mapTo(Integer.class).findOne();
         });
         return optional.isPresent() ? (Integer)optional.get() : 0;
      } catch (Exception var3) {
         LOG.error(ErrorLogFormatter.formatException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_13, var3, new Object[]{var3.getMessage()}));
         throw new OracleCDCRecoverableException(new StageException(OracleErrors.ORACLE_CDC_CLIENT_LOG_MINER_13, new Object[]{var3}));
      }
   }

   private void printCurrentLogs() {
      if (this.listSessionLogs) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("Listing current logs registered in V$LOGMNR_LOGS:");

            try {
               PreparedStatement statement = this.summonConnection().prepareCall("SELECT * FROM V$LOGMNR_LOGS ORDER BY LOW_SCN");

               try {
                  ResultSet resultSet = statement.executeQuery();

                  try {
                     ResultSetMetaData metaData = resultSet.getMetaData();
                     int columnCount = metaData.getColumnCount();
                     int order = 0;
                     StringBuilder logLine = new StringBuilder();

                     while(resultSet.next()) {
                        ++order;
                        logLine.append("\n$LOGMNR_LOGS ").append("(").append(order).append("): ");

                        for(int i = 1; i <= columnCount; ++i) {
                           logLine.append("\n\t ").append(metaData.getColumnName(i)).append(" -> ").append(resultSet.getString(i));
                        }

                        LOG.debug(logLine.toString());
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
               } catch (Throwable var11) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var8) {
                        var11.addSuppressed(var8);
                     }
                  }

                  throw var11;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (SQLException var12) {
               LOG.warn("Failed to produce V$LOGMNR_LOGS contents listing: {}", var12.getMessage());
            }
         }

      }
   }

   private void printMatchedCurrentLogs() {
      if (this.listSessionLogs) {
         if (LOG.isTraceEnabled()) {
            try {
               LOG.trace("Matching current log list and actual log list");
               Set stored = this.currentLogList.toSetOfPaths();
               Jdbi jdbi = Jdbi.create(this.getConnection());
               Set actual = (Set)jdbi.withHandle((handle) -> {
                  return (Set)handle.createQuery(OracleCDCStatement.SELECT_ALL_LOGMINER_LOG.statement()).mapToBean(OracleLogMinerLog.class).list().stream().map(OracleLogMinerLog::getFileName).collect(Collectors.toSet());
               });
               stored.stream().filter((path) -> {
                  return !actual.contains(path);
               }).forEach((path) -> {
                  LOG.trace(String.format("\n\texpected - %s", path));
               });
               actual.stream().filter((path) -> {
                  return !stored.contains(path);
               }).forEach((path) -> {
                  LOG.trace(String.format("\n\t  actual - %s", path));
               });
               Stream var10000 = actual.stream();
               Objects.requireNonNull(stored);
               var10000.filter(stored::contains).forEach((path) -> {
                  LOG.trace(String.format("\n\t    both - %s", path));
               });
            } catch (Exception var4) {
               LOG.trace("Unable to print the matching of stored and actual redo logs lists");
            }
         }

      }
   }

   public LogListManager getCurrentLogList() {
      return this.currentLogList;
   }

   private Connection getConnection() throws OracleCDCUnrecoverableException {
      return this.connectionBodyguard.getSession(ConnectionBodyguard.SessionClient.STAGE_SESSION, this.context, this.state);
   }

   private Connection summonConnection() {
      return this.connectionBodyguard.summonSession();
   }

   public PreparedStatement getQueryContentStatement() {
      return this.queryContentStatement;
   }

   // $FF: synthetic method
   LogMinerSession(ConnectionBodyguard x0, Stage.Context x1, LogMinerWorkerState x2, int x3, Container x4, ZoneId x5, PreparedStatement x6, List x7, OracleCDCSourceState x8, int x9, int x10, int x11, Object x12) throws OracleCDCUnrecoverableException {
      this(x0, x1, x2, x3, x4, x5, x6, x7, x8, x9, x10, x11);
   }

   private static enum MiningStyle {
      DateTime,
      SystemChangeNumber;

      // $FF: synthetic method
      private static MiningStyle[] $values() {
         return new MiningStyle[]{DateTime, SystemChangeNumber};
      }
   }

   public static class Builder {
      private final ConnectionBodyguard connectionBodyguard;
      private final Stage.Context context;
      private final LogMinerWorkerState state;
      private DictionaryValues dictionarySource;
      private boolean continuousMine;
      private boolean scanUnsupportedOperations;
      private boolean committedDataOnly;
      private boolean ddlDictTracking;
      private int logminerQueryTimeout;
      private int windowWaitTime;
      private int windowWarmupTime;
      private final int databaseVersion;
      private final Container container;
      private final ZoneId zoneId;
      private List tablesForMining;
      private List trackedOperations;
      private OracleCDCSourceState stageState;
      private static final String NO_RESPONSE = " returned no result";
      private static final String ORACLE_RESPONSE_IS_MULTITENAT = "YES";
      private static final String ORACLE_RESPONSE_LOG_MINER_ENABLED = "ARCHIVELOG";
      private static final String ORACLE_RESPONSE_SUPPLEMENTAL_LOGGING_ENABLED_YES = "YES";
      private static final String ORACLE_RESPONSE_SUPPLEMENTAL_LOGGING_ENABLED_IMPLICIT = "IMPLICIT";
      private static final int LAST_NON_MULTITENANT_ORACLE_VERSION = 11;
      private boolean lobsEnabled;

      public Builder(ConnectionBodyguard connectionBodyguard, Stage.Context context, LogMinerWorkerState state, int databaseVersion, Container container, ZoneId zoneId) {
         this.dictionarySource = DictionaryValues.DICT_FROM_ONLINE_CATALOG;
         this.connectionBodyguard = (ConnectionBodyguard)Preconditions.checkNotNull(connectionBodyguard);
         this.context = (Stage.Context)Preconditions.checkNotNull(context);
         this.state = (LogMinerWorkerState)Preconditions.checkNotNull(state);
         this.databaseVersion = databaseVersion;
         this.container = container;
         this.zoneId = zoneId;
      }

      public Builder setContinuousMine(boolean continuousMine) {
         this.continuousMine = continuousMine;
         return this;
      }

      public Builder setScanUnsupportedOperations(boolean scanUnsupportedOperations) {
         this.scanUnsupportedOperations = scanUnsupportedOperations;
         return this;
      }

      public Builder enableLobs(boolean lobsEnabled) {
         this.lobsEnabled = lobsEnabled;
         return this;
      }

      public Builder setDictionarySource(DictionaryValues dictionarySource) {
         this.dictionarySource = (DictionaryValues)Preconditions.checkNotNull(dictionarySource);
         return this;
      }

      public Builder setCommittedDataOnly(boolean committedDataOnly) {
         this.committedDataOnly = committedDataOnly;
         return this;
      }

      public Builder setDDLDictTracking(boolean ddlDictTracking) {
         this.ddlDictTracking = ddlDictTracking;
         return this;
      }

      public Builder setTablesForMining(List tables) {
         this.tablesForMining = tables;
         return this;
      }

      public Builder setTrackedOperations(List operations) {
         this.trackedOperations = operations;
         return this;
      }

      public Builder setStageState(OracleCDCSourceState stageState) {
         this.stageState = stageState;
         return this;
      }

      public Builder setQueryTimeout(int logminerQueryTimeout) {
         this.logminerQueryTimeout = logminerQueryTimeout;
         return this;
      }

      public Builder setWindowWaitTime(int windowWaitTime) {
         this.windowWaitTime = windowWaitTime;
         return this;
      }

      public Builder setWindowWarmupTime(int windowWarmupTime) {
         this.windowWarmupTime = windowWarmupTime;
         return this;
      }

      public LogMinerSession build() throws OracleCDCRecoverableException, OracleCDCUnrecoverableException {
         List configOptions = new ArrayList();
         configOptions.add("DBMS_LOGMNR.NO_SQL_DELIMITER");
         configOptions.add("DBMS_LOGMNR." + this.dictionarySource.name());
         if (this.tablesForMining != null && !this.tablesForMining.isEmpty()) {
            if (this.trackedOperations != null && !this.trackedOperations.isEmpty()) {
               if (this.continuousMine) {
                  if (this.databaseVersion >= 19) {
                     throw new OracleCDCUnrecoverableException(new IllegalArgumentException("CONTINUOUS_MINE option not supported from Oracle 19 onwards"));
                  }

                  configOptions.add("DBMS_LOGMNR.CONTINUOUS_MINE");
               }

               if (this.committedDataOnly) {
                  configOptions.add("DBMS_LOGMNR.COMMITTED_DATA_ONLY");
               }

               if (this.ddlDictTracking) {
                  if (this.dictionarySource != DictionaryValues.DICT_FROM_REDO_LOGS) {
                     throw new OracleCDCUnrecoverableException(new IllegalArgumentException("DDL_DICT_TRACKING option only allowed for DICT_FROM_REDO_LOGS"));
                  }

                  configOptions.add("DBMS_LOGMNR.DDL_DICT_TRACKING");
               }

               LogMinerSession logMinerSession = new LogMinerSession(this.connectionBodyguard, this.context, this.state, this.databaseVersion, this.container, this.zoneId, this.createQueryContentStatement(), configOptions, this.stageState, this.logminerQueryTimeout, this.windowWaitTime, this.windowWarmupTime);
               logMinerSession.decideEmptyStringEqualsNull();
               logMinerSession.lobsEnabled = this.lobsEnabled;
               return logMinerSession;
            } else {
               throw new OracleCDCUnrecoverableException(new IllegalArgumentException("At least a database operation to be tracked must be configured"));
            }
         } else {
            throw new OracleCDCUnrecoverableException(new IllegalArgumentException("At least one table must be configured for mining"));
         }
      }

      private PreparedStatement createQueryContentStatement() throws OracleCDCUnrecoverableException {
         String containerColumn = this.container == null ? "" : ", src_con_uid ";
         String containerCondition = this.container == null ? "" : Utils.format(" and src_con_uid = {}", new Object[]{this.container.getContainerUniqueIdentifier()});
         String tablesCondition = this.buildTablesCondition(this.tablesForMining);
         String opsCondition = this.buildOperationsCondition(this.trackedOperations);
         String commitScnColumn = this.databaseVersion >= 11 ? "COMMIT_SCN" : "CSCN";

         try {
            PreparedStatement result;
            String restartCondition;
            String conditions;
            if (this.committedDataOnly) {
               restartCondition = Utils.format("(({} = ? AND SEQUENCE# > ?) OR {} > ?) {}", new Object[]{commitScnColumn, commitScnColumn, this.ddlDictTracking ? Utils.format(" OR (OPERATION_CODE = {} AND SCN > ?)", new Object[]{OracleCDCOperation.DDL.getCode()}) : ""});
               conditions = Utils.format("TIMESTAMP >= ? AND TIMESTAMP < ? AND {} AND {} AND ({})", new Object[]{tablesCondition, opsCondition, restartCondition});
               result = this.summonConnection().prepareStatement(Utils.format("SELECT SCN, USERNAME, OPERATION_CODE, TIMESTAMP, SQL_REDO, TABLE_NAME, {}, SEQUENCE#, CSF, XIDUSN, XIDSLT, XIDSQN, RS_ID, SSN, SEG_OWNER, ROLLBACK, ROW_ID, REDO_VALUE, UNDO_VALUE {} FROM V$LOGMNR_CONTENTS WHERE {} {}", new Object[]{commitScnColumn, containerColumn, conditions, containerCondition}));
            } else {
               restartCondition = Utils.format("OPERATION_CODE IN ({}, {})", new Object[]{OracleCDCOperation.COMMIT.getCode(), OracleCDCOperation.ROLLBACK.getCode()});
               conditions = Utils.format("TIMESTAMP >= ? AND TIMESTAMP < ? AND (({} AND {}) OR {})", new Object[]{tablesCondition, opsCondition, restartCondition});
               result = this.summonConnection().prepareStatement(Utils.format("SELECT SCN, USERNAME, OPERATION_CODE, TIMESTAMP, SQL_REDO, TABLE_NAME, {}, SEQUENCE#, CSF, XIDUSN, XIDSLT, XIDSQN, RS_ID, SSN, SEG_OWNER, ROLLBACK, ROW_ID, REDO_VALUE, UNDO_VALUE {} FROM V$LOGMNR_CONTENTS WHERE {} {}", new Object[]{commitScnColumn, containerColumn, conditions, containerCondition}));
            }

            return result;
         } catch (SQLException var9) {
            throw new OracleCDCUnrecoverableException(var9);
         }
      }

      @VisibleForTesting
      String buildTablesCondition(List schemaAndTableConfigs) {
         Multimap schemaTablesMap = LinkedListMultimap.create();
         Iterator var4 = schemaAndTableConfigs.iterator();

         while(var4.hasNext()) {
            SchemaTableConfigBean config = (SchemaTableConfigBean)var4.next();
            schemaTablesMap.put(config.schema, config.table);
         }

         StringJoiner schemaTableConditions = new StringJoiner(" OR ", "(", ")");
         Iterator var12 = schemaTablesMap.keySet().iterator();

         while(var12.hasNext()) {
            String schema = (String)var12.next();
            StringJoiner tableConditions = new StringJoiner(" OR ");
            List tableNames = new ArrayList();
            Iterator var9 = schemaTablesMap.get(schema).iterator();

            while(var9.hasNext()) {
               String table = (String)var9.next();
               if (this.isSqlLikePattern(table)) {
                  tableConditions.add(String.format("TABLE_NAME LIKE '%s' escape '%s'", table, OracleCDCSource.LIKE_ESCAPE_STRING));
               } else {
                  tableNames.add(String.format("'%s'", this.unlikeSqlLikePattern(table)));
                  if (tableNames.size() == 1000) {
                     tableConditions.add(String.format("TABLE_NAME IN (%s)", String.join(",", tableNames)));
                     tableNames.clear();
                  }
               }
            }

            if (!tableNames.isEmpty()) {
               tableConditions.add(String.format("TABLE_NAME IN (%s)", String.join(",", tableNames)));
            }

            if (this.isSqlLikePattern(schema)) {
               schemaTableConditions.add(String.format("((SEG_OWNER LIKE '%s' escape '%s') AND (%s))", schema, OracleCDCSource.LIKE_ESCAPE_STRING, tableConditions));
            } else {
               schemaTableConditions.add(String.format("((SEG_OWNER = '%s') AND (%s))", this.unlikeSqlLikePattern(schema), tableConditions));
            }
         }

         return schemaTableConditions.toString();
      }

      private String buildOperationsCondition(List operations) {
         Set processedOps = new HashSet();
         Iterator var3 = operations.iterator();

         while(var3.hasNext()) {
            ChangeTypeValues change = (ChangeTypeValues)var3.next();
            switch (change) {
               case INSERT:
                  processedOps.add(OracleCDCOperation.INSERT.getCode());
                  break;
               case UPDATE:
                  processedOps.add(OracleCDCOperation.UPDATE.getCode());
                  if (this.lobsEnabled) {
                     processedOps.add(OracleCDCOperation.LOB_WRITE.getCode());
                     processedOps.add(OracleCDCOperation.LOB_TRIM.getCode());
                     processedOps.add(OracleCDCOperation.LOB_ERASE.getCode());
                  }
                  break;
               case DELETE:
                  processedOps.add(OracleCDCOperation.DELETE.getCode());
                  break;
               case SELECT_FOR_UPDATE:
                  if (this.lobsEnabled) {
                     processedOps.add(OracleCDCOperation.LOB_WRITE.getCode());
                     processedOps.add(OracleCDCOperation.LOB_TRIM.getCode());
                     processedOps.add(OracleCDCOperation.LOB_ERASE.getCode());
                  }

                  processedOps.add(OracleCDCOperation.SELECT_FOR_UPDATE.getCode());
            }
         }

         if (this.ddlDictTracking) {
            processedOps.add(OracleCDCOperation.DDL.getCode());
         }

         if (this.scanUnsupportedOperations) {
            processedOps.add(OracleCDCOperation.UNSUPPORTED.getCode());
         }

         return Utils.format("OPERATION_CODE IN ({})", new Object[]{Joiner.on(',').join(processedOps.toArray())});
      }

      private boolean isSqlLikePattern(String s) {
         return OracleCDCSource.unescapedOracleWildcard.matcher(s).find();
      }

      private String unlikeSqlLikePattern(String s) {
         return s.replaceAll("\\/", "");
      }

      private Connection getConnection() throws OracleCDCUnrecoverableException {
         return this.connectionBodyguard.getSession(ConnectionBodyguard.SessionClient.LOGMINER_SESSION, this.context, this.state);
      }

      private Connection summonConnection() {
         return this.connectionBodyguard.summonSession();
      }
   }
}
