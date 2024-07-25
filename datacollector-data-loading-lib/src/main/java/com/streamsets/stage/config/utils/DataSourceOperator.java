package com.streamsets.stage.config.utils;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.DataLoadingErrors;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.sql.SQLTransientConnectionException;
import java.sql.Statement;
import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataSourceOperator {
   private static final Logger LOG = LoggerFactory.getLogger(DataSourceOperator.class);
   private static final int DEFAULT_QUERIES_PER_SECOND = 0;
   private static final int DEFAULT_MAX_QUERY_WAIT_TIME_IN_SEC = 0;
   private static final int DEFAULT_RETRIES = 1;
   private static final int DEFAULT_RETRY_INTERVAL_IN_SEC = 60;
   private final RecoverableDataSource dataSource;
   private final int maxQueryWaitTimeInSec;
   private final RateLimiter queryRateLimiter;
   private final DataSourceRetryPolicy retryPolicy;

   private DataSourceOperator(Stage.Context context, RecoverableDataSource dataSource, int queriesPerSecond, int maxQueryWaitTimeInSec, int retries, int retryIntervalInSec) {
      this.dataSource = dataSource;
      this.maxQueryWaitTimeInSec = maxQueryWaitTimeInSec;
      this.queryRateLimiter = this.createQueryRateLimiter(queriesPerSecond);
      this.retryPolicy = new DataSourceRetryPolicy(context, dataSource, retries, (long)retryIntervalInSec);
   }

   public StatementJob query(String query) {
      return new StatementJob(query);
   }

   public PreparedStatementJob prepareQuery(String query) {
      return new PreparedStatementJob(query);
   }

   @VisibleForTesting
   public ResultSet cacheResultSet(ResultSet resultSet) throws SQLException {
      CachedRowSet cachedResultSet;
      if (resultSet == null) {
         cachedResultSet = null;
      } else {
         cachedResultSet = RowSetProvider.newFactory().createCachedRowSet();
         cachedResultSet.populate(resultSet);
      }

      return cachedResultSet;
   }

   private RateLimiter createQueryRateLimiter(int queriesPerSecond) {
      BigDecimal rateLimit = new BigDecimal(queriesPerSecond);
      return rateLimit.signum() < 1 ? null : RateLimiter.create(rateLimit.doubleValue());
   }

   public void terminate() {
      if (this.dataSource != null) {
         try {
            this.dataSource.close();
         } catch (Exception var2) {
            LOG.warn("Error terminating DataSource", var2);
         }
      }

   }

   // $FF: synthetic method
   DataSourceOperator(Stage.Context x0, RecoverableDataSource x1, int x2, int x3, int x4, int x5, Object x6) {
      this(x0, x1, x2, x3, x4, x5);
   }

   public class StatementJob extends Job {
      public StatementJob(String query) {
         super(query, null);
      }

      public Boolean execute() throws SQLException {
         return (Boolean)this.submit(() -> {
            return (Boolean)this.doExecute((statement) -> {
               return statement.execute(this.query);
            });
         });
      }

      public Integer executeUpdate() throws SQLException {
         return (Integer)this.submit(() -> {
            return (Integer)this.doExecute((statement) -> {
               return statement.executeUpdate(this.query);
            });
         });
      }

      public ResultSet executeQuery() throws SQLException {
         return (ResultSet)this.submit(() -> {
            return (ResultSet)this.doExecute((statement) -> {
               return DataSourceOperator.this.cacheResultSet(statement.executeQuery(this.query));
            });
         });
      }

      public ResultSet executeWithResultSet() throws SQLException {
         return (ResultSet)this.submit(() -> {
            return (ResultSet)this.doExecute((statement) -> {
               statement.execute(this.query);
               return DataSourceOperator.this.cacheResultSet(statement.getResultSet());
            });
         });
      }

      private Object doExecute(StatementExecutor executor) throws SQLException {
         Connection connection = DataSourceOperator.this.dataSource.getConnection();

         Object var4;
         try {
            Statement statement = connection.createStatement();

            try {
               statement.setQueryTimeout(Integer.max(0, this.timeout));
               var4 = executor.execute(statement);
            } catch (Throwable var8) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var9) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var6) {
                  var9.addSuppressed(var6);
               }
            }

            throw var9;
         }

         if (connection != null) {
            connection.close();
         }

         return var4;
      }
   }

   public class PreparedStatementJob extends Job {
      PreparedStatementPreparer preparedStatementPreparer = null;

      public PreparedStatementJob(String query) {
         super(query, null);
      }

      public PreparedStatementJob preparePreparedStatement(PreparedStatementPreparer preparedStatementPreparer) {
         this.preparedStatementPreparer = preparedStatementPreparer;
         return this;
      }

      public Boolean execute() throws SQLException {
         return (Boolean)this.submit(() -> {
            return (Boolean)this.doExecute(PreparedStatement::execute);
         });
      }

      public Integer executeUpdate() throws SQLException {
         return (Integer)this.submit(() -> {
            return (Integer)this.doExecute(PreparedStatement::executeUpdate);
         });
      }

      public ResultSet executeQuery() throws SQLException {
         return (ResultSet)this.submit(() -> {
            return (ResultSet)this.doExecute((statement) -> {
               return DataSourceOperator.this.cacheResultSet(statement.executeQuery());
            });
         });
      }

      public ResultSet executeWithResultSet() throws SQLException {
         return (ResultSet)this.submit(() -> {
            return (ResultSet)this.doExecute((statement) -> {
               statement.execute();
               return DataSourceOperator.this.cacheResultSet(statement.getResultSet());
            });
         });
      }

      protected Object doExecute(PreparedStatementExecutor executor) throws SQLException {
         Connection connection = DataSourceOperator.this.dataSource.getConnection();

         Object var4;
         try {
            PreparedStatement statement = connection.prepareStatement(this.query);

            try {
               if (this.preparedStatementPreparer != null) {
                  this.preparedStatementPreparer.prepare(statement);
               }

               var4 = executor.execute(statement);
            } catch (Throwable var8) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var9) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var6) {
                  var9.addSuppressed(var6);
               }
            }

            throw var9;
         }

         if (connection != null) {
            connection.close();
         }

         return var4;
      }
   }

   public abstract class Job {
      protected final String query;
      protected int timeout;
      protected ExceptionIgnorer exceptionIgnorer;
      protected boolean retry;

      private Job(String query) {
         this.timeout = DataSourceOperator.this.maxQueryWaitTimeInSec;
         this.exceptionIgnorer = null;
         this.retry = true;
         this.query = query;
      }

      public Job timeout(int timeout) {
         this.timeout = timeout;
         return this;
      }

      public Job ignoreException(ExceptionIgnorer exceptionIgnorer) {
         this.exceptionIgnorer = exceptionIgnorer;
         return this;
      }

      public Job retry(boolean retry) {
         this.retry = retry;
         return this;
      }

      public abstract Boolean execute() throws SQLException;

      public abstract Integer executeUpdate() throws SQLException;

      public abstract ResultSet executeQuery() throws SQLException;

      public abstract ResultSet executeWithResultSet() throws SQLException;

      protected Object launch(QueryExecutor executor) throws SQLException {
         try {
            return executor.execute();
         } catch (SQLException var3) {
            return this.handleException(var3);
         }
      }

      private Object handleException(SQLException ex) throws SQLException {
         if (this.exceptionIgnorer != null && this.exceptionIgnorer.ignore(ex)) {
            DataSourceOperator.LOG.warn("Ignoring SQL Error executing query {}: {}", this.query, ex.getMessage());
            return null;
         } else {
            throw ex;
         }
      }

      private void waitIfNeeded() {
         if (DataSourceOperator.this.queryRateLimiter != null) {
            DataSourceOperator.this.queryRateLimiter.acquire();
         }

      }

      protected Object submit(QueryExecutor executor) throws SQLException {
         DataSourceOperator.LOG.debug("Submitting query for execution {}", this.query);
         this.waitIfNeeded();
         long startTime = System.currentTimeMillis();

         try {
            Object result;
            if (this.retry) {
               result = DataSourceOperator.this.retryPolicy.getRetry().executeCallable(() -> {
                  return this.launch(executor);
               });
            } else {
               result = this.launch(executor);
            }

            DataSourceOperator.LOG.debug("SQL Query {} executed successfully after {} milliseconds", this.query, System.currentTimeMillis() - startTime);
            return result;
         } catch (SQLTimeoutException var5) {
            DataSourceOperator.LOG.error("SQL Timeout Error after {} milliseconds executing query {}: {}", new Object[]{System.currentTimeMillis() - startTime, this.query, var5.getMessage()});
            throw var5;
         } catch (SQLTransientConnectionException var6) {
            DataSourceOperator.LOG.error("SQL Transient Connection Error after {} milliseconds executing query {}: {}", new Object[]{System.currentTimeMillis() - startTime, this.query, var6.getMessage()});
            throw var6;
         } catch (SQLException var7) {
            DataSourceOperator.LOG.error("SQL Error after {} milliseconds executing query {}: {}", new Object[]{System.currentTimeMillis() - startTime, this.query, var7.getMessage()});
            throw var7;
         } catch (Exception var8) {
            DataSourceOperator.LOG.error("Error after {} milliseconds executing query {}: {}", new Object[]{System.currentTimeMillis() - startTime, this.query, var8.getMessage()});
            throw new StageException(DataLoadingErrors.DATA_LOADING_100, new Object[]{this.query, var8});
         }
      }

      // $FF: synthetic method
      Job(String x1, Object x2) {
         this(x1);
      }
   }

   public interface PreparedStatementPreparer {
      void prepare(PreparedStatement var1) throws SQLException;
   }

   public interface ExceptionIgnorer {
      boolean ignore(SQLException var1);
   }

   private interface PreparedStatementExecutor {
      Object execute(PreparedStatement var1) throws SQLException;
   }

   private interface StatementExecutor {
      Object execute(Statement var1) throws SQLException;
   }

   private interface QueryExecutor {
      Object execute() throws SQLException;
   }

   public static class Builder {
      private Stage.Context context;
      private RecoverableDataSource dataSource;
      private int queriesPerSecond = 0;
      private int maxQueryWaitTimeInSec = 0;
      private int retries = 1;
      private int retryIntervalInSec = 60;

      public Builder setContext(Stage.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDataSource(RecoverableDataSource dataSource) {
         this.dataSource = dataSource;
         return this;
      }

      public Builder setQueriesPerSecond(int queriesPerSecond) {
         this.queriesPerSecond = queriesPerSecond;
         return this;
      }

      public Builder setQueryMaxWaitTime(int maxQueryWaitTimeInSec) {
         this.maxQueryWaitTimeInSec = maxQueryWaitTimeInSec;
         return this;
      }

      public Builder setQueryMaxRetries(int retries) {
         this.retries = retries;
         return this;
      }

      public Builder setQueryRetryInterval(int retryIntervalInSec) {
         this.retryIntervalInSec = retryIntervalInSec;
         return this;
      }

      public DataSourceOperator build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.dataSource != null, "dataSource cannot be NULL");
         return new DataSourceOperator(this.context, this.dataSource, this.queriesPerSecond, this.maxQueryWaitTimeInSec, this.retries, this.retryIntervalInSec);
      }
   }
}
