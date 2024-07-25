package com.streamsets.datacollector.runner.explorer;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import org.jetbrains.annotations.NotNull;

public class AsyncCommandExecutor {
   private final ExecutorService executorService;
   private final DelayQueue timeoutQueue;
   private final Map commandMap;
   private final AtomicLong counter;
   private volatile boolean shutdown;

   public AsyncCommandExecutor(int poolSize, String name) {
      Preconditions.checkArgument(poolSize > 0, String.format("PoolSize %d must be greater than zero", poolSize));
      this.executorService = new SafeScheduledExecutorService(poolSize + 1, name);
      this.timeoutQueue = new DelayQueue();
      this.commandMap = new ConcurrentHashMap();
      this.executorService.submit(this.houseKeeper());
      this.counter = new AtomicLong();
   }

   String createId() {
      return Long.toString(this.counter.getAndIncrement());
   }

   public void shutdown() {
      this.shutdown = true;
      this.executorService.shutdownNow();
   }

   Runnable houseKeeper() {
      return () -> {
         do {
            if (this.shutdown) {
               return;
            }

            try {
               DelayCommand delayedFuture = (DelayCommand)this.timeoutQueue.poll(100L, TimeUnit.MILLISECONDS);
               if (delayedFuture != null) {
                  delayedFuture.popped();
                  if (!delayedFuture.getFuture().isDone() && !delayedFuture.getFuture().isCancelled()) {
                     delayedFuture.getFuture().cancel(true);
                     delayedFuture.getCommand().onTimeOut();
                  }
               }
            } catch (InterruptedException var2) {
               return;
            }
         } while(!Thread.currentThread().isInterrupted());

      };
   }

   boolean isInExecutor(String id) {
      return this.commandMap.containsKey(id);
   }

   public CommandFuture submit(Command command, long timeoutMillis) {
      String commandId = this.createId();
      final Runnable remover = () -> {
         this.commandMap.remove(commandId);
      };
      final Future future = this.executorService.submit(() -> {
         Object var2;
         try {
            var2 = command.call();
         } finally {
            remover.run();
         }

         return var2;
      });
      final DelayCommand delayCommand = new DelayCommand(commandId, command, future, timeoutMillis, remover);
      this.commandMap.put(delayCommand.getId(), delayCommand);
      this.timeoutQueue.add(delayCommand);
      return new CommandFuture() {
         public String getCommandId() {
            return delayCommand.getId();
         }

         public boolean cancel(boolean mayInterruptIfRunning) {
            boolean var2;
            try {
               var2 = future.cancel(mayInterruptIfRunning);
            } finally {
               remover.run();
            }

            return var2;
         }

         public boolean isCancelled() {
            return future.isCancelled();
         }

         public boolean isDone() {
            return future.isDone();
         }

         public Object get() throws InterruptedException, ExecutionException {
            return future.get();
         }

         public Object get(long timeout, @NotNull TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
            return future.get(timeout, unit);
         }
      };
   }

   public boolean cancel(String id) {
      boolean canceled = false;
      DelayCommand delayCommand = (DelayCommand)this.commandMap.remove(id);
      if (delayCommand != null) {
         delayCommand.getFuture().cancel(true);
         delayCommand.command.onCancel();
         canceled = true;
      }

      return canceled;
   }

   public interface Command extends Callable {
      default void onCancel() {
      }

      default void onTimeOut() {
      }
   }

   @VisibleForTesting
   static class DelayCommand implements Delayed {
      private final String id;
      private final Command command;
      private final Future future;
      private final long popTime;
      private final Runnable onPop;

      public DelayCommand(String id, Command command, Future future, long delayInMillis, Runnable onPop) {
         this.id = id;
         this.command = command;
         this.future = future;
         this.onPop = onPop;
         this.popTime = System.currentTimeMillis() + delayInMillis;
      }

      public String getId() {
         return this.id;
      }

      public Command getCommand() {
         return this.command;
      }

      public Future getFuture() {
         return this.future;
      }

      public void popped() {
         this.onPop.run();
      }

      public long getDelay(@NotNull TimeUnit unit) {
         long millisToPop = this.popTime - System.currentTimeMillis();
         return unit.convert(millisToPop, TimeUnit.MILLISECONDS);
      }

      public int compareTo(@NotNull Delayed o) {
         return (int)(this.getDelay(TimeUnit.MILLISECONDS) - o.getDelay(TimeUnit.MILLISECONDS));
      }

      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            DelayCommand that = (DelayCommand)o;
            return this.id.equals(that.id);
         } else {
            return false;
         }
      }

      public int hashCode() {
         return this.id.hashCode();
      }
   }

   public interface CommandFuture extends Future {
      String getCommandId();
   }
}
