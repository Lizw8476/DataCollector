package com.streamsets.pipeline.stage.origin.jdbc.cdc.repository;

import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DatabaseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DependencyException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.NoErrorException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.resilience.RetryPoliciesRepository;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.CallLogMinerEnd;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.Container;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.Instance;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.DatabaseState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.JdbiLogger;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import com.zaxxer.hikari.HikariDataSource;
import java.lang.invoke.SerializedLambda;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Optional;
import oracle.i18n.text.OraCharsetProvider;
import oracle.i18n.text.OraMapTable;
import oracle.jdbc.OracleTypes;
import org.apache.commons.lang3.StringUtils;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.statement.Query;
import org.jdbi.v3.core.statement.StatementExceptions;
import org.jdbi.v3.core.statement.Update;
import org.jdbi.v3.core.statement.StatementExceptions.MessageRendering;

public class DatabaseRepository {
   private final OracleCDCOriginRealm realm;
   private final SessionScope scope;
   private Container container;
   private String vendor;
   private HikariDataSource hikari = null;
   private Connection connection = null;
   private JdbcUtil util;
   private Jdbi jdbi;
   private String searchStringEscape;

   public DatabaseRepository(OracleCDCOriginRealm realm, SessionScope scope) {
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Instantiating a new repository", scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
      this.realm = realm;
      this.scope = scope;
      this.checkDependencies();
      this.setupJdbcUtil();
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Instantiated a new repository {}", this.scope.scope, this.hashCode(), this.hashCode());
   }

   private void checkDependencies() {
      ArrayList errorCodes = new ArrayList();

      try {
         OracleTypes var10000 = new OracleTypes() {
         };
      } catch (Throwable var5) {
         errorCodes.add(OracleCDCOriginError.ORACLE_CDC_1150);
      }

      try {
         new OraCharsetProvider();
      } catch (Throwable var4) {
         errorCodes.add(OracleCDCOriginError.ORACLE_CDC_1151);
      }

      try {
         new OraMapTable();
      } catch (Throwable var3) {
         errorCodes.add(OracleCDCOriginError.ORACLE_CDC_1152);
      }

      if (!errorCodes.isEmpty()) {
         throw new DependencyException(errorCodes);
      }
   }

   private void setupJdbcUtil() {
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Creating a new util", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
      this.util = UtilsProvider.getJdbcUtil();
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Created a new util {}", this.scope.scope, this.hashCode(), this.util == null ? "<null>" : this.util.hashCode());
   }

   private boolean isDataSourceHealthy() {
      return this.getHikari() != null && !this.getHikari().isClosed();
   }

   private boolean isConnectionHealthy() {
      boolean connectionHealthy = true;

      try {
         if (this.getConnection() != null && !this.getConnection().isClosed()) {
            if (!this.getConnection().isValid(30)) {
               LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Connection is not healthy or check timed out... {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());

               for(int i = 0; i < 120; ++i) {
                  Thread.sleep(1000L);
                  connectionHealthy = this.getConnection().isValid(i % 2 == 0 ? 0 : 30);
                  if (connectionHealthy) {
                     break;
                  }

                  LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Connection health check failed in try {} - {}", this.scope.scope, this.hashCode(), i, this.connection == null ? "<null>" : this.connection.hashCode());
               }

               if (connectionHealthy) {
                  LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Connection health check succeeded {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
               } else {
                  LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Connection health check failed {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
               }
            }
         } else {
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Connection is unhealthy {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
            connectionHealthy = false;
         }
      } catch (Exception var3) {
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Connection is not healthy due to exception {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode(), var3);
         connectionHealthy = false;
      }

      if (this.getJdbi() == null) {
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Connection is not healthy due to missing jdbi {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
         connectionHealthy = false;
      }

      return connectionHealthy;
   }

   private boolean isSessionHealthy() {
      return this.isDataSourceHealthy() && this.isConnectionHealthy();
   }

   private void createDataSource() throws DatabaseException {
      if (!this.isDataSourceHealthy()) {
         try {
            this.destroyDataSource();
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Creating a new datasource", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
            this.hikari = this.getRealm().getConfiguration().hikari.createDataSource();
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Created a new datasource {}", this.scope.scope, this.hashCode(), this.hikari == null ? "<null>" : this.hikari.hashCode());
            this.reportPoolSize();
         } catch (Exception var2) {
            throw new DatabaseException(var2);
         }
      }

   }

   private void createConnection() throws DatabaseException {
      if (!this.isConnectionHealthy()) {
         try {
            this.destroyConnection();
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Creating a new connection", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
            this.connection = this.hikari.getConnection();
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Created a new connection {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
            this.reportPoolSize();
            this.getConnection().setAutoCommit(false);
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Creating a new jdbi", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
            this.jdbi = (Jdbi)Jdbi.create(this.getConnection()).setSqlLogger(new JdbiLogger());
            ((StatementExceptions)this.jdbi.getConfig(StatementExceptions.class)).setMessageRendering(MessageRendering.DETAIL);
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Created a new jdbi {}", this.scope.scope, this.hashCode(), this.jdbi == null ? "<null>" : this.jdbi.hashCode());
            this.reportPoolSize();
         } catch (Exception var2) {
            throw new DatabaseException(var2);
         }
      }

   }

   private void recoverSession() throws DatabaseException, StageError {
      try {
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Recovering a session", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
         RetryPoliciesRepository.DATABASE_CONNECTION.retry(this.getRealm(), this::createSession);
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Recovered a session {}", this.scope.scope, this.hashCode(), this.hashCode());
         this.reportPoolSize();
      } catch (DatabaseException var2) {
         throw var2;
      } catch (StageError var3) {
         throw var3;
      } catch (Throwable var4) {
         throw new DatabaseException(var4);
      }
   }

   private Connection createSession() throws DatabaseException, StageError {
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Creating a session", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
      this.createDataSource();
      this.createConnection();
      this.configureSession();
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Created a session {}", this.scope.scope, this.hashCode(), this.hashCode());
      this.reportPoolSize();
      return this.connection;
   }

   private void destroyDataSource() {
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Destroying a datasource", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
      if (this.getHikari() != null) {
         LogVault.debug(LogVault.$connection, "Database Repository {}: Actually destroying a datasource {}", this.scope.scope, this.hashCode(), this.hikari == null ? "<null>" : this.hikari.hashCode());
         this.getHikari().close();
         this.hikari = null;
      }

      this.reportPoolSize();
   }

   private void destroyConnection() {
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Destroying a connection", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
      if (this.getHikari() != null && this.getConnection() != null) {
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Actually destroying a connection (1) {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Evicting a connection {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
         this.getHikari().evictConnection(this.getConnection());
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Evicted a connection", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
         this.reportPoolSize();
      }

      if (this.getConnection() != null) {
         try {
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Actually destroying a connection (2) {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Closing a connection {}", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
            this.getConnection().close();
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Closed a connection", this.scope.scope, this.hashCode(), this.connection == null ? "<null>" : this.connection.hashCode());
            this.reportPoolSize();
         } catch (Exception var5) {
         } finally {
            this.connection = null;
         }
      }

      this.jdbi = null;
      this.reportPoolSize();
   }

   public void destroySession() {
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Destroying a session", this.scope.scope, this.hashCode(), LogVault.isDebugEnabled() ? new NoErrorException() : null);
      this.destroyConnection();
      this.destroyDataSource();
      LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Destroyed a session {}", this.scope.scope, this.hashCode(), this.hashCode());
      this.reportPoolSize();
   }

   private void configureSession() throws DatabaseException, StageError {
      switch (this.getScope()) {
         case ROOT:
            this.switchSessionToRoot();
            break;
         case OWNER:
         case MONITOR:
         case LARGE_OBJECT:
            this.switchSessionToPluggable();
            break;
         default:
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0022, new Object[]{this.getScope() == null ? "<null" : this.getScope().name()});
      }

      try {
         this.getJdbi().withHandle((handle) -> {
            return ((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionTimeZone.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).execute();
         });
         this.getJdbi().withHandle((handle) -> {
            return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionTimeFormat.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionTimeFormatParameters.format.name(), "'HH24:MI:SS.FF'")).execute();
         });
         this.getJdbi().withHandle((handle) -> {
            return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionZonedTimeFormat.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionZonedTimeFormatParameters.format.name(), "'HH24:MI:SS.FF TZH:TZM'")).execute();
         });
         this.getJdbi().withHandle((handle) -> {
            return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionDateFormat.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionDateFormatParameters.format.name(), "'DD-MM-YYYY HH24:MI:SS'")).execute();
         });
         this.getJdbi().withHandle((handle) -> {
            return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionTimestampFormat.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionTimeStampFormatParameters.format.name(), "'YYYY-MM-DD HH24:MI:SS.FF'")).execute();
         });
         this.getJdbi().withHandle((handle) -> {
            return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionZonedTimestampFormat.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionZonedTimeStampFormatParameters.format.name(), "'YYYY-MM-DD HH24:MI:SS.FF TZH:TZM'")).execute();
         });
         this.getJdbi().withHandle((handle) -> {
            return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionNumericFormat.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionNumericFormatParameters.format.name(), "'.,'")).execute();
         });
         this.searchStringEscape = this.getUtil().getSearchStringEscape(this.getConnection());
      } catch (Exception var2) {
         throw new DatabaseException(var2);
      }

      this.describeSession();
   }

   private void switchSessionToRoot() throws DatabaseException, StageError {
      if (!StringUtils.isEmpty(this.getRealm().getConfiguration().hikari.pluggableDatabase)) {
         try {
            this.getJdbi().withHandle((handle) -> {
               return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionContainer.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionContainerParameters.container.name(), "cdb$root")).execute();
            });
         } catch (Exception var2) {
            throw new DatabaseException(var2);
         }
      }

      this.describeCurrentContainer();
   }

   private void switchSessionToPluggable() throws DatabaseException, StageError {
      if (!StringUtils.isEmpty(this.getRealm().getConfiguration().hikari.pluggableDatabase)) {
         try {
            this.getJdbi().withHandle((handle) -> {
               return ((Update)((Update)handle.createUpdate(OracleCDCOriginStatement.SetSessionContainer.statement()).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.SetSessionContainerParameters.container.name(), this.getRealm().getConfiguration().hikari.pluggableDatabase)).execute();
            });
         } catch (Exception var2) {
            throw new DatabaseException(var2);
         }
      }

      this.describeCurrentContainer();
   }

   private void describeSession() throws StageError {
      this.describeDatabaseVendor();
      this.describeCurrentInstance();
      this.describeCurrentContainer();
      this.describeDatabaseState();
   }

   private void describeDatabaseVendor() throws StageError {
      try {
         this.vendor = this.getUtil().getDatabaseVendor(this.getConnection());
      } catch (Exception var2) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_1181, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var2), var2});
      }
   }

   private void describeCurrentInstance() throws StageError {
      if (LogVault.isDebugEnabled(LogVault.$connection)) {
         try {
            Optional optional = (Optional)this.getJdbi().withHandle((handle) -> {
               return ((Query)handle.createQuery(OracleCDCOriginStatement.SelectCurrentInstance.statement()).setFetchSize(this.getRealm().getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).mapToBean(Instance.class).findOne();
            });
            if (!optional.isPresent()) {
               throw new StageError(OracleCDCOriginError.ORACLE_CDC_0016, new Object[0]);
            }

            Instance instance = (Instance)optional.get();
            LogVault.info(LogVault.$connection, "Connected to Oracle instance: {} - {} - {}", instance.getInstanceNumber(), instance.getInstanceName(), instance.getHostName());
         } catch (StageError var3) {
            throw var3;
         } catch (Exception var4) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0017, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var4), var4});
         }
      }

   }

   private void describeCurrentContainer() throws StageError {
      try {
         Optional optional = (Optional)this.jdbi.withHandle((handle) -> {
            return ((Query)handle.createQuery(OracleCDCOriginStatement.SelectCurrentContainer.statement()).setFetchSize(this.getRealm().getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).mapToBean(Container.class).findOne();
         });
         if (optional.isPresent()) {
            this.container = (Container)optional.get();
            LogVault.info((LogVault)LogVault.$connection, (String)"Connected to Oracle container: {}", (Object)this.container);
         } else {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0018, new Object[0]);
         }
      } catch (StageError var2) {
         throw var2;
      } catch (Exception var3) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_0019, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var3), var3});
      }
   }

   private void describeDatabaseState() throws StageError {
      if (LogVault.isDebugEnabled(LogVault.$connection)) {
         try {
            Optional optional = (Optional)this.jdbi.withHandle((handle) -> {
               return ((Query)handle.createQuery(OracleCDCOriginStatement.GetCurrentDatabaseState.statement()).setFetchSize(this.getRealm().getConfiguration().tuning.fetchSize).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).mapToBean(DatabaseState.class).findOne();
            });
            if (!optional.isPresent()) {
               throw new StageError(OracleCDCOriginError.ORACLE_CDC_0020, new Object[0]);
            }

            DatabaseState state = (DatabaseState)optional.get();
            LogVault.info((LogVault)LogVault.$connection, (String)"Database state: {}", (Object)state);
         } catch (StageError var3) {
            throw var3;
         } catch (Exception var4) {
            throw new StageError(OracleCDCOriginError.ORACLE_CDC_0021, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var4), var4});
         }
      }

   }

   public Connection summonSession() {
      return this.connection;
   }

   public Jdbi summonInterpreter() {
      return this.jdbi;
   }

   public Connection getSession() throws DatabaseException, StageError {
      if (this.getRealm().isInactive()) {
         LogVault.info(LogVault.$connection, "Shutdown in progress. Request for a new connection ignored");
      } else if (!this.isSessionHealthy()) {
         this.recoverSession();
      }

      return this.summonSession();
   }

   public Jdbi getInterpreter() throws DatabaseException, StageError {
      if (this.getRealm().isInactive()) {
         LogVault.info(LogVault.$connection, "Shutdown in progress. Request for a JDBI client ignored");
      } else {
         this.getSession();
      }

      return this.getJdbi();
   }

   public Connection pingSession() throws DatabaseException, StageError {
      if (this.getRealm().isInactive()) {
         LogVault.info(LogVault.$connection, "Shutdown in progress. Ignoring ping on session");
      } else if (!this.isSessionHealthy()) {
         this.getSession();
      } else {
         try {
            LogVault.info((LogVault)LogVault.$connection, (String)"Waiting {} milliseconds to recover from a transient database state...", (Object)OracleCDCConstants.getConnectionPingTimeout());
            Thread.sleep(30000L);
         } catch (InterruptedException var2) {
            Thread.currentThread().interrupt();
         }
      }

      return this.summonSession();
   }

   private OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   private SessionScope getScope() {
      return this.scope;
   }

   private HikariDataSource getHikari() {
      return this.hikari;
   }

   public String getVendor() {
      return this.vendor;
   }

   public Container getContainer() {
      return this.container;
   }

   public Connection getConnection() {
      return this.connection;
   }

   private JdbcUtil getUtil() {
      return this.util;
   }

   private Jdbi getJdbi() {
      return this.jdbi;
   }

   public String getSearchStringEscape() {
      return this.searchStringEscape;
   }

   private void reportPoolSize() {
      if (this.hikari != null) {
         if (this.hikari.getHikariPoolMXBean() != null) {
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Datasource size: {} - {} - {}", this.scope.scope, this.hashCode(), this.hikari.hashCode(), this.hikari.getHikariPoolMXBean().hashCode(), this.hikari.getHikariPoolMXBean().getActiveConnections());
         } else {
            LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Datasource size: {} - {} - {}", this.scope.scope, this.hashCode(), this.hikari.hashCode(), null, -1);
         }
      } else {
         LogVault.debug(LogVault.$connection, "Database Repository monitor {} - {}: Datasource size: {} - {} - {}", this.scope.scope, this.hashCode(), null, null, -1);
      }

   }

   public void teardown() {
      try {
         (new CallLogMinerEnd(this.getRealm(), SessionScope.ROOT)).call(this.jdbi);
      } catch (Throwable var3) {
      }

      try {
         this.destroySession();
      } catch (Throwable var2) {
      }

   }

   // $FF: synthetic method
   private static Object $deserializeLambda$(SerializedLambda lambda) {
      switch (lambda.getImplMethodName()) {
         case "createSession":
            if (lambda.getImplMethodKind() == 7 && lambda.getFunctionalInterfaceClass().equals("io/vavr/CheckedFunction0") && lambda.getFunctionalInterfaceMethodName().equals("apply") && lambda.getFunctionalInterfaceMethodSignature().equals("()Ljava/lang/Object;") && lambda.getImplClass().equals("com/streamsets/pipeline/stage/origin/jdbc/cdc/repository/DatabaseRepository") && lambda.getImplMethodSignature().equals("()Ljava/sql/Connection;")) {
               return (DatabaseRepository)lambda.getCapturedArg(0)::createSession;
            }
         default:
            throw new IllegalArgumentException("Invalid lambda deserialization");
      }
   }
}
