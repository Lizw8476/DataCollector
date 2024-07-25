package com.streamsets.datacollector.execution.store;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.manager.PipelineStateImpl;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.ExecutionMode;
import java.util.List;
import java.util.Map;

public class SlavePipelineStateStore implements PipelineStateStore {
   private volatile PipelineState pipelineState;

   public PipelineState edited(String user, String name, String rev, ExecutionMode executionMode, boolean isRemote, Map metadata) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public void delete(String name, String rev) throws PipelineStoreException {
      throw new UnsupportedOperationException();
   }

   public PipelineState saveState(String user, String name, String rev, PipelineStatus status, String message, Map attributes, ExecutionMode executionMode, String metrics, int retryAttempt, long nextRetryTimeStamp) throws PipelineStoreException {
      if (this.pipelineState == null || this.pipelineState.getPipelineId().equals(name) && this.pipelineState.getRev().equals(rev)) {
         if (attributes == null) {
            attributes = this.getState(name, rev).getAttributes();
         }

         this.pipelineState = new PipelineStateImpl(user, name, rev, status, message, System.currentTimeMillis(), attributes, ExecutionMode.SLAVE, metrics, retryAttempt, nextRetryTimeStamp);
         return this.pipelineState;
      } else {
         throw new PipelineStoreException(ContainerError.CONTAINER_0212, new Object[]{name, rev, ExecutionMode.SLAVE, this.pipelineState.getPipelineId(), this.pipelineState.getRev()});
      }
   }

   public PipelineState getState(String name, String rev) throws PipelineStoreException {
      if (this.pipelineState != null && this.pipelineState.getPipelineId().equals(name) && this.pipelineState.getRev().equals(rev)) {
         return this.pipelineState;
      } else {
         throw new PipelineStoreException(ContainerError.CONTAINER_0211, new Object[]{name, rev, ExecutionMode.SLAVE});
      }
   }

   public PipelineState getStateFromRunHistory(String jobId, String jobRunCount) {
      return null;
   }

   public List getHistory(String name, String rev, boolean fromBeginning) throws PipelineStoreException {
      return ImmutableList.of(this.pipelineState);
   }

   public void deleteHistory(String name, String rev) {
      throw new UnsupportedOperationException();
   }

   public void init() {
   }

   public void destroy() {
   }
}
