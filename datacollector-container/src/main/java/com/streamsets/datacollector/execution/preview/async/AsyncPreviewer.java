package com.streamsets.datacollector.execution.preview.async;

import com.streamsets.datacollector.execution.PreviewOutput;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.RawPreview;
import com.streamsets.datacollector.execution.preview.common.PreviewError;
import com.streamsets.datacollector.execution.preview.sync.SyncPreviewer;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.inject.Inject;
import javax.ws.rs.core.MultivaluedMap;

public class AsyncPreviewer implements Previewer {
   private final SyncPreviewer syncPreviewer;
   private final SafeScheduledExecutorService executorService;
   private Future future;

   @Inject
   public AsyncPreviewer(SyncPreviewer syncPreviewer, SafeScheduledExecutorService executorService) {
      this.syncPreviewer = syncPreviewer;
      this.executorService = executorService;
   }

   public String getId() {
      return this.syncPreviewer.getId();
   }

   public String getName() {
      return this.syncPreviewer.getName();
   }

   public String getRev() {
      return this.syncPreviewer.getRev();
   }

   public Pipeline getRawPipeline() throws PipelineException {
      return this.syncPreviewer.getRawPipeline();
   }

   public Map getConnections() {
      return this.syncPreviewer.getConnections();
   }

   public List getInterceptorConfs() {
      return this.syncPreviewer.getInterceptorConfs();
   }

   public void validateConfigs(long timeoutMillis) {
      Callable callable = () -> {
         this.syncPreviewer.validateConfigs(timeoutMillis);
         return null;
      };
      this.future = this.executorService.submit(callable);
      this.scheduleTimeout(timeoutMillis);
   }

   public RawPreview getRawSource(int maxLength, MultivaluedMap<String, String> previewParams) throws PipelineException {
      return this.syncPreviewer.getRawSource(maxLength, previewParams);
   }

   public void start(int batches, int batchSize, boolean skipTargets, boolean skipLifecycleEvents, String stopStage, List stagesOverride, long timeoutMillis, boolean testOrigin) {
      Callable callable = () -> {
         this.syncPreviewer.start(batches, batchSize, skipTargets, skipLifecycleEvents, stopStage, stagesOverride, timeoutMillis, testOrigin);
         return null;
      };
      this.future = this.executorService.submit(callable);
      this.scheduleTimeout(timeoutMillis);
   }

   public void stop() {
      if (this.future != null) {
         synchronized(this.future) {
            if (!this.future.isDone()) {
               this.syncPreviewer.prepareForTimeout();
               this.future.cancel(true);
               this.syncPreviewer.stop();
            } else {
               this.syncPreviewer.runAfterActionsIfNecessary();
            }
         }
      }

   }

   public boolean waitForCompletion(long timeoutMillis) throws PipelineException {
      if (this.future == null) {
         throw new PipelineRuntimeException(PreviewError.PREVIEW_0001, new Object[0]);
      } else {
         try {
            this.future.get(timeoutMillis, TimeUnit.MILLISECONDS);
            return true;
         } catch (ExecutionException var4) {
            if (var4.getCause() instanceof PipelineException) {
               throw (PipelineException)var4.getCause();
            } else {
               throw new PipelineException(PreviewError.PREVIEW_0003, new Object[]{var4.toString(), var4});
            }
         } catch (TimeoutException | InterruptedException var5) {
            return false;
         }
      }
   }

   public PreviewStatus getStatus() {
      return this.syncPreviewer.getStatus();
   }

   public PreviewOutput getOutput() {
      return !this.future.isDone() && this.syncPreviewer.getOutput() == null ? null : this.syncPreviewer.getOutput();
   }

   private void scheduleTimeout(long timeoutMillis) {
      this.executorService.schedule(new Callable() {
         public Object call() throws PipelineException {
            if (AsyncPreviewer.this.future != null) {
               synchronized(AsyncPreviewer.this.future) {
                  if (!AsyncPreviewer.this.future.isDone()) {
                     AsyncPreviewer.this.syncPreviewer.prepareForTimeout();
                     AsyncPreviewer.this.future.cancel(true);
                     AsyncPreviewer.this.syncPreviewer.timeout();
                     return true;
                  }
               }
            }

            return false;
         }
      }, timeoutMillis, TimeUnit.MILLISECONDS);
   }
}
