package com.streamsets.pipeline.lib.executor;

import com.streamsets.datacollector.security.GroupsInScope;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Assert;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TestSafeScheduledExecutorService {
   private static final Logger LOG = LoggerFactory.getLogger(TestSafeScheduledExecutorService.class);

   @Test
   public void testCorePoolSize() throws Exception {
      long start = System.currentTimeMillis();
      ScheduledExecutorService executorService = new SafeScheduledExecutorService(1, "test");
      Runnable sleepy = new Runnable() {
         public void run() {
            Utils.checkState(ThreadUtil.sleep(110L), "Interrupted while sleeping");
         }
      };
      Future future1 = executorService.submit(sleepy);
      Future future2 = executorService.submit(sleepy);
      future1.get();
      future2.get();
      long elapsed = System.currentTimeMillis() - start;
      Assert.assertTrue("Elapsed was " + elapsed + " expected between 200 and 30000", elapsed > 200L && elapsed < 30000L);
   }

   @Test(
      expected = SafeScheduledExecutorServiceRethrowsException.class
   )
   public void testSubmitReturnFutureThrowsException() throws Throwable {
      ScheduledExecutorService executorService = new SafeScheduledExecutorService(1, "test");
      Future future = executorService.submit(new RunnableWhichThrows());

      try {
         future.get();
      } catch (ExecutionException var4) {
         throw var4.getCause();
      }
   }

   @Test(
      expected = SafeScheduledExecutorServiceRethrowsException.class
   )
   public void testScheduleAtFixedRateReturnFutureThrowsException() throws Throwable {
      ScheduledExecutorService executorService = new SafeScheduledExecutorService(1, "test");
      Future future = executorService.scheduleAtFixedRate(new RunnableWhichThrows(), 0L, 10L, TimeUnit.DAYS);

      try {
         future.get();
      } catch (ExecutionException var4) {
         throw var4.getCause();
      }

      executorService.shutdown();
   }

   @Test(
      expected = SafeScheduledExecutorServiceRethrowsException.class
   )
   public void testScheduleWithFixedDelayReturnFutureThrowsException() throws Throwable {
      ScheduledExecutorService executorService = new SafeScheduledExecutorService(1, "test");
      Future future = executorService.scheduleWithFixedDelay(new RunnableWhichThrows(), 0L, 10L, TimeUnit.DAYS);

      try {
         future.get();
      } catch (ExecutionException var4) {
         throw var4.getCause();
      }

      executorService.shutdown();
   }

   @Test(
      expected = SafeScheduledExecutorServiceRethrowsException.class
   )
   public void testScheduleReturnFutureThrowsException() throws Throwable {
      ScheduledExecutorService executorService = new SafeScheduledExecutorService(1, "test");
      Future future = executorService.schedule(new RunnableWhichThrows(), 0L, TimeUnit.DAYS);

      try {
         future.get();
      } catch (ExecutionException var4) {
         throw var4.getCause();
      }

      executorService.shutdown();
   }

   @Test
   public void testGroupsInContextRunnable() throws Exception {
      SafeScheduledExecutorService executorService = new SafeScheduledExecutorService(1, "test");
      GroupsInScope.execute(Collections.singleton("g"), () -> {
         Future future1 = executorService.submit(new Runnable() {
            public void run() {
               Assert.assertEquals(Collections.singleton("g"), GroupsInScope.getUserGroupsInScope());
            }
         });
         future1.get();
         return null;
      });
      executorService.shutdown();
   }

   @Test
   public void testSubjectInContextCallable() throws Exception {
      SafeScheduledExecutorService executorService = new SafeScheduledExecutorService(1, "test");
      GroupsInScope.execute(Collections.singleton("g"), () -> {
         Future future1 = executorService.submit(new Callable() {
            public Void call() throws Exception {
               Assert.assertEquals(Collections.singleton("g"), GroupsInScope.getUserGroupsInScope());
               return null;
            }
         });
         future1.get();
         return null;
      });
      executorService.shutdown();
   }

   static class RunnableWhichThrows implements Runnable {
      public void run() {
         throw new SafeScheduledExecutorServiceRethrowsException();
      }
   }

   static class SafeScheduledExecutorServiceRethrowsException extends RuntimeException {
   }

   static class ExecutorSupportForTests extends ExecutorSupport {
      private AtomicInteger uncaughtThrowableInRunnableCount = new AtomicInteger(0);

      public ExecutorSupportForTests(Logger logger) {
         super(logger);
      }

      public void uncaughtThrowableInRunnable(Throwable throwable, Runnable delegate, String delegateName) {
         this.uncaughtThrowableInRunnableCount.incrementAndGet();
         super.uncaughtThrowableInRunnable(throwable, delegate, delegateName);
      }
   }
}
