package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerSession;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCSource;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.QueryBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error.OracleCDCRecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.error.OracleCDCUnrecoverableException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.LogMinerWorkerState;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.JdbiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConnectionBodyguard {
   private static final Logger LOG = LoggerFactory.getLogger(ConnectionBodyguard.class);
   private final JdbcUtil jdbcUtil = UtilsProvider.getJdbcUtil();
   private final HikariPoolConfigBean hikariConfigBean;
   private final OracleCDCConfigBean oracleCDCConfigBean;
   private HikariDataSource dataSource = null;
   private Connection connection = null;
   private Jdbi jdbi;
   private Container container;
   private String searchStringEscape;

   public ConnectionBodyguard(HikariPoolConfigBean hikariConfigBean, OracleCDCConfigBean oracleCDCConfigBean) {
      this.hikariConfigBean = hikariConfigBean;
      this.oracleCDCConfigBean = oracleCDCConfigBean;
   }

   public void initialize() throws OracleCDCUnrecoverableException {
      if (!this.hikariConfigBean.driverClassName.isEmpty()) {
         try {
            Class.forName(this.hikariConfigBean.driverClassName);
         } catch (ClassNotFoundException var2) {
            throw new OracleCDCUnrecoverableException(var2);
         }
      }

   }

   private boolean isDataSourceHealthy() {
      return this.dataSource != null && !this.dataSource.isClosed();
   }

   private boolean isConnectionHealthy() {
      boolean connectionHealthy = true;

      try {
         if (this.connection == null || this.connection.isClosed() || !this.connection.isValid(OracleCDCConstants.getConnectionValidationTimeout())) {
            connectionHealthy = false;
         }
      } catch (NullPointerException | SQLException var3) {
         connectionHealthy = false;
      }

      if (this.jdbi == null) {
         connectionHealthy = false;
      }

      return connectionHealthy;
   }

   private boolean isSessionHealthy() {
      return this.isDataSourceHealthy() && this.isConnectionHealthy();
   }

   private void createDataSource() throws OracleCDCRecoverableException {
      if (!this.isDataSourceHealthy()) {
         try {
            this.destroyDataSource();
            this.dataSource = this.jdbcUtil.createDataSourceForRead(this.hikariConfigBean);
         } catch (StageException var2) {
            throw new OracleCDCRecoverableException(var2);
         }
      }

   }

   private void createConnection() throws OracleCDCRecoverableException {
      if (!this.isConnectionHealthy()) {
         try {
            this.destroyConnection();
            this.connection = this.dataSource.getConnection();
            this.connection.setAutoCommit(false);
            this.jdbi = Jdbi.create(this.connection);
         } catch (NullPointerException | SQLException var2) {
            throw new OracleCDCRecoverableException(var2);
         }
      }

   }

   public void createSessionConnection() throws OracleCDCRecoverableException {
      this.createDataSource();
      this.createConnection();
      this.configureSession();
   }

   private void destroyDataSource() {
      if (this.dataSource != null) {
         this.dataSource.close();
         this.dataSource = null;
      }

   }

   private void destroyConnection() {
      if (this.dataSource != null && this.connection != null) {
         this.dataSource.evictConnection(this.connection);
      }

      if (this.connection != null) {
         try {
            this.connection.close();
         } catch (NullPointerException | SQLException var5) {
         } finally {
            this.connection = null;
         }
      }

      this.jdbi = null;
   }

   public void destroySession() {
      this.destroyConnection();
      this.destroyDataSource();
   }

   public void configureSession() throws OracleCDCRecoverableException {
      this.switchSessionToRoot();

      try {
         this.jdbi.withHandle((handle) -> {
            return handle.createUpdate((new QueryBuilder()).query(OracleCDCStatement.SET_SESSION_TIMEZONE.statement()).build()).execute();
         });
         this.jdbi.withHandle((handle) -> {
            return handle.createUpdate((new QueryBuilder()).query(OracleCDCStatement.SET_SESSION_DATEFORMAT.statement()).bind(OracleCDCStatement.SetSessionDateFormatParameters.FORMAT.parameter(), "DD-MM-YYYY HH24:MI:SS").build()).execute();
         });
         this.jdbi.withHandle((handle) -> {
            return handle.createUpdate((new QueryBuilder()).query(OracleCDCStatement.SET_SESSION_TIMESTAMP_FORMAT.statement()).bind(OracleCDCStatement.SetSessionTimeStampFormatParameters.FORMAT.parameter(), "YYYY-MM-DD HH24:MI:SS.FF").build()).execute();
         });
         this.jdbi.withHandle((handle) -> {
            return handle.createUpdate((new QueryBuilder()).query(OracleCDCStatement.SET_SESSION_ZONED_TIMESTAMP_FORMAT.statement()).bind(OracleCDCStatement.SetSessionZonedTimeStampFormatParameters.FORMAT.parameter(), "YYYY-MM-DD HH24:MI:SS.FF TZH:TZM").build()).execute();
         });
         this.jdbi.withHandle((handle) -> {
            return handle.createUpdate((new QueryBuilder()).query(OracleCDCStatement.SET_SESSION_NUMERIC_FORMAT.statement()).bind(OracleCDCStatement.SetSessionNumericFormatParameters.FORMAT.parameter(), ".,").build()).execute();
         });
         this.searchStringEscape = this.jdbcUtil.getSearchStringEscape(this.connection);
      } catch (SQLException | NullPointerException | JdbiException var2) {
         throw new OracleCDCRecoverableException(var2);
      }

      this.describeSession();
      this.switchSessionToPluggable();
      this.configureCurrentContainer();
      this.switchSessionToRoot();
   }

   private void recoverSession(SessionClient client, Stage.Context context, LogMinerWorkerState state) throws OracleCDCUnrecoverableException {
      OracleCDCConstants.RetryPolicy policy = OracleCDCConstants.RetryPolicy.RECOVER_DATABASE_SESSION;

      for(int iteration = 0; (long)iteration < policy.getBackoffRetries() && !this.isSessionHealthy() && !context.isStopped() && !state.isShutdownRequested(); ++iteration) {
         if (iteration > 0) {
            long sleepTime = policy.time((long)iteration);

            try {
               LOG.debug("Recovering DataBase session for {}... Waiting {} milliseconds before retry {} out of {}", new Object[]{client.client(), sleepTime, iteration, policy.getBackoffRetries() - 1L});
               Thread.sleep(sleepTime);
            } catch (InterruptedException var9) {
               Thread.currentThread().interrupt();
            }
         }

         if (!context.isStopped() && !state.isShutdownRequested()) {
            try {
               LOG.debug("Recovering DataBase session for {}... Try {} out of {}", new Object[]{client.client(), iteration, policy.getBackoffRetries() - 1L});
               this.createSessionConnection();
            } catch (OracleCDCRecoverableException var10) {
               if ((long)(iteration + 1) == policy.getBackoffRetries()) {
                  LOG.error("Error while recovering DataBase session for {}. Try {} out of {}", new Object[]{client.client(), iteration, policy.getBackoffRetries() - 1L, var10});
                  throw new OracleCDCUnrecoverableException(var10);
               }

               LOG.warn("DataBase session for {} recovery failure {} out of {}", new Object[]{client.client(), iteration, policy.getBackoffRetries() - 1L, var10});
            }
         } else {
            LOG.info("Shutdown in progress. Ignoring recovery on session...");
         }
      }

   }

   public void switchSessionToRoot() throws OracleCDCRecoverableException {
      if (!StringUtils.isEmpty(this.oracleCDCConfigBean.pdb)) {
         try {
            this.jdbi.withHandle((handle) -> {
               return handle.createUpdate((new QueryBuilder()).query(OracleCDCStatement.SET_SESSION_CONTAINER.statement()).bind(OracleCDCStatement.SetSessionContainerParameters.CONTAINER.parameter(), "cdb$root").build()).execute();
            });
         } catch (JdbiException var2) {
            throw new OracleCDCRecoverableException(var2);
         }
      }

      this.describeCurrentContainer();
   }

   public void switchSessionToPluggable() throws OracleCDCRecoverableException {
      if (!StringUtils.isEmpty(this.oracleCDCConfigBean.pdb)) {
         try {
            this.jdbi.withHandle((handle) -> {
               return handle.createUpdate((new QueryBuilder()).query(OracleCDCStatement.SET_SESSION_CONTAINER.statement()).bind(OracleCDCStatement.SetSessionContainerParameters.CONTAINER.parameter(), this.oracleCDCConfigBean.pdb).build()).execute();
            });
         } catch (JdbiException var2) {
            throw new OracleCDCRecoverableException(var2);
         }
      }

      this.describeCurrentContainer();
   }

   private void configureCurrentContainer() {
      try {
         Optional optional = (Optional)this.jdbi.withHandle((handle) -> {
            return handle.createQuery(OracleCDCStatement.SELECT_CURRENT_CONTAINER_UID.statement()).mapToBean(Container.class).findOne();
         });
         if (optional.isPresent()) {
            this.container = (Container)optional.get();
            LOG.info("Connected to Oracle container uid: {}", this.container);
         } else {
            LOG.warn("No Oracle current container uid found");
         }
      } catch (Exception var2) {
         LOG.warn("Unable to obtain current Oracle container uid", var2);
      }

   }

   private void describeSession() {
      this.describeCurrentInstance();
      this.describeCurrentContainer();
      this.describeCurrentContext();
   }

   private void describeCurrentInstance() {
      if (LOG.isDebugEnabled()) {
         try {
            Optional optional = (Optional)this.jdbi.withHandle((handle) -> {
               return handle.createQuery(OracleCDCStatement.SELECT_CURRENT_INSTANCE.statement()).mapToBean(OracleInstance.class).findOne();
            });
            if (optional.isPresent()) {
               OracleInstance instance = (OracleInstance)optional.get();
               LOG.info("Connected to Oracle instance: {} - {} - {}", new Object[]{instance.getInstanceNumber(), instance.getInstanceName(), instance.getHostName()});
            } else {
               LOG.warn("No Oracle current instance found");
            }
         } catch (Exception var3) {
            LOG.warn("Unable to obtain current Oracle instance", var3);
         }
      }

   }

   private void describeCurrentContainer() {
      if (!StringUtils.isEmpty(this.oracleCDCConfigBean.pdb) && LOG.isDebugEnabled()) {
         try {
            Optional optional = (Optional)this.jdbi.withHandle((handle) -> {
               return handle.createQuery(OracleCDCStatement.SELECT_CURRENT_CONTAINER.statement()).mapTo(String.class).findOne();
            });
            if (optional.isPresent()) {
               String container = (String)optional.get();
               LOG.info("Connected to Oracle container: {}", container);
            } else {
               LOG.warn("No Oracle current container found");
            }
         } catch (Exception var3) {
            LOG.warn("Unable to obtain current Oracle container", var3);
         }
      }

   }

   private void describeCurrentContext() {
      if (LOG.isDebugEnabled()) {
         try {
            ((Map)this.jdbi.withHandle((handle) -> {
               return (Map)handle.createQuery(OracleCDCStatement.SELECT_SESSION_CONTEXT.statement()).mapToMap().one();
            })).forEach((key, value) -> {
               LOG.debug(String.format("Session context value: %s - %s", key, value));
            });
         } catch (Exception var2) {
            LOG.warn("Unable to report the relevant database clock values", var2);
         }
      }

   }

   public Connection summonSession() {
      return this.connection;
   }

   public Jdbi summonInterpreter() {
      return this.jdbi;
   }

   public Connection getSession(SessionClient connectionClient, Stage.Context context, LogMinerWorkerState state) throws OracleCDCUnrecoverableException {
      if (!context.isStopped() && !state.isShutdownRequested()) {
         if (!this.isSessionHealthy()) {
            this.recoverSession(connectionClient, context, state);
         }
      } else {
         LOG.info("Shutdown in progress. Ignoring providing a new session session...");
      }

      return this.summonSession();
   }

   public Connection pingSession(SessionClient connectionClient, Stage.Context context, LogMinerWorkerState state) throws OracleCDCUnrecoverableException {
      if (!context.isStopped() && !state.isShutdownRequested()) {
         if (!this.isSessionHealthy()) {
            this.recoverSession(connectionClient, context, state);
         } else {
            try {
               LOG.debug("Waiting {} milliseconds to recover from a transient database state...", OracleCDCConstants.getConnectionPingTimeout());
               Thread.sleep((long)OracleCDCConstants.getConnectionPingTimeout());
            } catch (InterruptedException var5) {
               Thread.currentThread().interrupt();
            }
         }
      } else {
         LOG.info("Shutdown in progress. Ignoring ping on session...");
      }

      return this.summonSession();
   }

   public Jdbi getInterpreter(SessionClient connectionClient, Stage.Context context, LogMinerWorkerState state) throws OracleCDCUnrecoverableException {
      if (!context.isStopped() && !state.isShutdownRequested()) {
         this.getSession(connectionClient, context, state);
      } else {
         LOG.info("Shutdown in progress. Ignoring providing a JDBI client...");
      }

      return this.jdbi;
   }

   public JdbcUtil getJdbcUtil() {
      return this.jdbcUtil;
   }

   public Container getContainer() {
      return this.container;
   }

   public String getSearchStringEscape() {
      return this.searchStringEscape;
   }

   public static enum SessionClient {
      STAGE_SESSION(OracleCDCSource.class.getName()),
      LOGMINER_SESSION(LogMinerSession.class.getSimpleName());

      private final String client;

      private SessionClient(String client) {
         this.client = client;
      }

      public String client() {
         return this.client;
      }

      // $FF: synthetic method
      private static SessionClient[] $values() {
         return new SessionClient[]{STAGE_SESSION, LOGMINER_SESSION};
      }
   }

   public static enum SessionMode {
      DDL,
      DML;

      // $FF: synthetic method
      private static SessionMode[] $values() {
         return new SessionMode[]{DDL, DML};
      }
   }
}
