package com.streamsets.stage.config.utils;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.DataLoadingErrors;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.vavr.CheckedFunction0;
import java.lang.invoke.SerializedLambda;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecoverableDataSource extends HikariDataSource {
   private static final Logger LOG = LoggerFactory.getLogger(RecoverableDataSource.class);
   private static final int WAIT_FOR_INACTIVE_CONNECTION_PERIOD = 1000;
   private static final int RETRY_MAX_ATTEMPTS = 5;
   private static final Duration RETRY_WAIT_DURATION;
   private HikariDataSource dataSource;
   private final HikariConfig hikariConfig;
   private final Stage.Context context;
   private final CheckedFunction0 connectionSupplier;
   private final Lock lock = new ReentrantLock();
   private final Condition condition;
   private final AtomicBoolean canSuspendPool;
   private volatile boolean poolSuspended;

   public RecoverableDataSource(HikariConfig config, Stage.Context context) {
      this.condition = this.lock.newCondition();
      this.canSuspendPool = new AtomicBoolean(true);
      this.poolSuspended = false;
      this.hikariConfig = config;
      this.context = context;
      this.connectionSupplier = this.configureConnectionSupplier();
   }

   public void init() {
      this.dataSource = new HikariDataSource(this.hikariConfig);
   }

   public HikariConfig getHikariConfig() {
      return this.hikariConfig;
   }

   public void restartPool() {
      if (this.canSuspendPool.get() && !this.poolSuspended) {
         synchronized(this) {
            try {
               if (this.canSuspendPool.get() && !this.poolSuspended) {
                  LOG.debug("Evicting current Data Source Connections and restarting Hikari Pool");
                  this.poolSuspended = true;
                  this.dataSource.getHikariPoolMXBean().softEvictConnections();
                  this.waitForActiveConnections();
                  this.init();
                  this.notifyAll();
               }
            } finally {
               this.poolSuspended = false;
            }
         }
      }

   }

   private void waitForActiveConnections() {
      long elapsed = 0L;

      try {
         this.lock.lock();

         while(!this.context.isPreview() && !this.context.isStopped() && this.dataSource.getHikariPoolMXBean().getActiveConnections() > 0 && this.dataSource.getHikariConfigMXBean().getConnectionTimeout() > elapsed) {
            elapsed += 1000L;
            this.condition.await(1000L, TimeUnit.MILLISECONDS);
         }
      } catch (InterruptedException var7) {
         Thread.currentThread().interrupt();
         throw new StageException(DataLoadingErrors.DATA_LOADING_00, new Object[]{var7});
      } finally {
         this.lock.unlock();
      }

   }

   public void close() {
      super.close();
      if (this.dataSource != null && !this.dataSource.isClosed()) {
         this.dataSource.close();
      }

   }

   private CheckedFunction0 configureConnectionSupplier() {
      RetryConfig config = RetryConfig.custom().maxAttempts(5).waitDuration(RETRY_WAIT_DURATION).retryOnException((throwable) -> {
         LOG.error("Recovering SQL DataSource. Reason: ", throwable);

         try {
            this.restartPool();
         } catch (Exception var3) {
            LOG.error("Failed to recover SQL DataSource: ", var3);
         }

         return !this.context.isPreview() && !this.context.isStopped();
      }).build();
      RetryRegistry registry = RetryRegistry.of(config);
      Retry retry = registry.retry("DataSourceConnectionSupplier", config);
      return Retry.decorateCheckedSupplier(retry, () -> {
         return this.dataSource.getConnection();
      });
   }

   public Connection getConnection() throws SQLException {
      long startTime = System.currentTimeMillis();

      Connection var3;
      try {
         this.waitIfSuspended();
         var3 = (Connection)this.connectionSupplier.apply();
      } catch (InterruptedException var8) {
         Thread.currentThread().interrupt();
         throw new StageException(DataLoadingErrors.DATA_LOADING_00, new Object[]{var8});
      } catch (Throwable var9) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_00, new Object[]{var9});
      } finally {
         LOG.debug("DataSource connection supplied in: {} milliseconds", System.currentTimeMillis() - startTime);
      }

      return var3;
   }

   private void waitIfSuspended() throws InterruptedException {
      if (this.poolSuspended) {
         synchronized(this) {
            while(!this.context.isPreview() && !this.context.isStopped() && this.poolSuspended) {
               this.wait();
            }
         }
      } else {
         this.canSuspendPool.set(true);
      }

   }

   // $FF: synthetic method
   private Supplier<Connection> $deserializeLambda$(SerializedLambda lambda) {
      switch (lambda.getImplMethodName()) {
         case "lambda$configureConnectionSupplier$370c464d$1":
            if (lambda.getImplMethodKind() == 7 && lambda.getFunctionalInterfaceClass().equals("io/vavr/CheckedFunction0") && lambda.getFunctionalInterfaceMethodName().equals("apply") && lambda.getFunctionalInterfaceMethodSignature().equals("()Ljava/lang/Object;") && lambda.getImplClass().equals("com/streamsets/stage/config/utils/RecoverableDataSource") && lambda.getImplMethodSignature().equals("()Ljava/sql/Connection;")) {
               return () -> {
                  try {
                     return this.dataSource.getConnection();
                  } catch (SQLException e) {
                     throw new RuntimeException(e);
                  }
               };
            }
         default:
            throw new IllegalArgumentException("Invalid lambda deserialization");
      }
   }

   static {
      RETRY_WAIT_DURATION = Duration.of(10L, ChronoUnit.SECONDS);
   }
}
