package com.streamsets.pipeline.lib.executor;

import com.streamsets.datacollector.security.GroupsInScope;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class SafeScheduledExecutorService extends ScheduledThreadPoolExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(SafeScheduledExecutorService.class);
   private final String name;
   private ExecutorSupport executorSupport;

   public SafeScheduledExecutorService(int corePoolSize, final String name) {
      this(corePoolSize, name, new ThreadFactory() {
         private final ThreadFactory defaultThreadFactory = Executors.defaultThreadFactory();

         public Thread newThread(Runnable r) {
            Thread thread = this.defaultThreadFactory.newThread(r);
            thread.setDaemon(true);
            thread.setName(name + "-" + thread.getName());
            return thread;
         }
      });
   }

   public SafeScheduledExecutorService(int corePoolSize, String name, ThreadFactory threadFactory) {
      super(corePoolSize, threadFactory);
      this.executorSupport = new ExecutorSupport(LOG);
      this.name = name;
   }

   public String getName() {
      return this.name;
   }

   public Future submit(Runnable runnable) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      return super.submit(new SafeRunnable(user, entity, runnable, true));
   }

   public List invokeAll(Collection tasks) throws InterruptedException {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      List wrappedTasks = new ArrayList(tasks.size());
      Iterator var5 = tasks.iterator();

      while(var5.hasNext()) {
         Callable task = (Callable)var5.next();
         wrappedTasks.add(new SafeCallable(user, entity, task, true));
      }

      return super.invokeAll(wrappedTasks);
   }

   public List invokeAll(Collection tasks, long timeout, TimeUnit unit) throws InterruptedException {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      List wrappedTasks = new ArrayList(tasks.size());
      Iterator var8 = tasks.iterator();

      while(var8.hasNext()) {
         Callable task = (Callable)var8.next();
         wrappedTasks.add(new SafeCallable(user, entity, task, true));
      }

      return super.invokeAll(wrappedTasks, timeout, unit);
   }

   public Object invokeAny(Collection tasks) throws InterruptedException, ExecutionException {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      List wrappedTasks = new ArrayList(tasks.size());
      Iterator var5 = tasks.iterator();

      while(var5.hasNext()) {
         Callable task = (Callable)var5.next();
         wrappedTasks.add(new SafeCallable(user, entity, task, true));
      }

      return super.invokeAny(wrappedTasks);
   }

   public Object invokeAny(Collection tasks, long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      List wrappedTasks = new ArrayList(tasks.size());
      Iterator var8 = tasks.iterator();

      while(var8.hasNext()) {
         Callable task = (Callable)var8.next();
         wrappedTasks.add(new SafeCallable(user, entity, task, true));
      }

      return super.invokeAny(wrappedTasks, timeout, unit);
   }

   public Future submit(Callable task) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      return super.submit(new SafeCallable(user, entity, task, true));
   }

   public Future submit(Runnable task, Object result) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      return super.submit(new SafeRunnable(user, entity, task, true), result);
   }

   public ScheduledFuture scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      return super.scheduleAtFixedRate(new SafeRunnable(user, entity, command, true), initialDelay, period, unit);
   }

   public ScheduledFuture scheduleWithFixedDelay(Runnable command, long initialDelay, long period, TimeUnit unit) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      return super.scheduleWithFixedDelay(new SafeRunnable(user, entity, command, true), initialDelay, period, unit);
   }

   public ScheduledFuture schedule(Runnable command, long delay, TimeUnit unit) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      return super.schedule(new SafeRunnable(user, entity, command, true), delay, unit);
   }

   public ScheduledFuture schedule(Callable callable, long delay, TimeUnit unit) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      return super.schedule(new SafeCallable(user, entity, callable, true), delay, unit);
   }

   public void execute(Runnable command) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      super.execute(new SafeRunnable(user, entity, command, false));
   }

   private static String getAsyncUserName(String user) {
      return user == null ? "*?" : (user.startsWith("*") ? user : "*" + user);
   }

   private static String getEntity(String entity) {
      return entity == null ? "-" : entity;
   }

   void setExecutorSupport(ExecutorSupport executorSupport) {
      this.executorSupport = executorSupport;
   }

   public void scheduleAtFixedRateAndForget(Runnable command, long initialDelay, long period, TimeUnit unit) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      super.scheduleAtFixedRate(new SafeRunnable(user, entity, command, false), initialDelay, period, unit);
   }

   public void submitAndForget(Runnable runnable) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      super.submit(new SafeRunnable(user, entity, runnable, false));
   }

   public void scheduleWithFixedDelayAndForget(Runnable command, long initialDelay, long period, TimeUnit unit) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      super.scheduleWithFixedDelay(new SafeRunnable(user, entity, command, false), initialDelay, period, unit);
   }

   public void scheduleAndForget(Runnable command, long delay, TimeUnit unit) {
      String user = MDC.get("s-user");
      String entity = MDC.get("s-entity");
      super.schedule(new SafeRunnable(user, entity, command, false), delay, unit);
   }

   private class SafeRunnable implements Runnable {
      private final Callable callable;

      public SafeRunnable(String user, String entity, Runnable delegate, boolean propagateErrors) {
         this.callable = SafeScheduledExecutorService.this.new SafeCallable(user, entity, Executors.callable(delegate), propagateErrors);
      }

      public void run() {
         try {
            this.callable.call();
         } catch (Throwable var2) {
            if (var2 instanceof RuntimeException) {
               throw (RuntimeException)var2;
            } else if (var2 instanceof Error) {
               throw (Error)var2;
            } else {
               throw new RuntimeException(var2);
            }
         }
      }
   }

   private class SafeCallable implements Callable {
      private final Set groups = GroupsInScope.getUserGroupsInScope();
      private final String user;
      private final String entity;
      private final Callable delegate;
      private final String delegateName;
      private final boolean propagateErrors;

      public SafeCallable(String user, String entity, Callable delegate, boolean propagateErrors) {
         this.user = user;
         this.entity = entity;
         this.delegate = delegate;
         this.delegateName = delegate.toString();
         this.propagateErrors = propagateErrors;
      }

      public Object call() throws Exception {
         return GroupsInScope.execute(this.groups, () -> {
            MDC.put("s-user", SafeScheduledExecutorService.getAsyncUserName(this.user));
            MDC.put("s-entity", SafeScheduledExecutorService.getEntity(this.entity));

            Object var2;
            try {
               Object var1 = this.delegate.call();
               return var1;
            } catch (Throwable var6) {
               SafeScheduledExecutorService.this.executorSupport.uncaughtThrowableInCallable(var6, this.delegate, this.delegateName);
               if (this.propagateErrors) {
                  throw var6;
               }

               var2 = null;
            } finally {
               MDC.clear();
            }

            return var2;
         });
      }
   }
}
