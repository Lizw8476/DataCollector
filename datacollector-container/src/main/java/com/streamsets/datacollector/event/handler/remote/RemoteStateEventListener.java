package com.streamsets.datacollector.event.handler.remote;

import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import javax.inject.Inject;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RemoteStateEventListener implements StateEventListener {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteStateEventListener.class);
   private static final String REMOTE_EVENTS_QUEUE_CAPACITY = "remote.events.queue.capacity";
   private static final int REMOTE_EVENTS_QUEUE_CAPACITY_DEFAULT = 1000;
   private final int capacity;
   private BlockingQueue pipelineStateQueue;

   @Inject
   public RemoteStateEventListener(Configuration conf) {
      this.capacity = conf.get("remote.events.queue.capacity", 1000);
   }

   public void init() {
      this.pipelineStateQueue = new ArrayBlockingQueue(this.capacity);
   }

   public void onStateChange(PipelineState fromState, PipelineState toState, String toStateJson, ThreadUsage threadUsage, Map offset) throws PipelineException {
      Object isRemote = toState.getAttributes().get("IS_REMOTE_PIPELINE");
      if (isRemote != null && (Boolean)isRemote) {
         if (this.pipelineStateQueue.offer(new ImmutablePair(toState, offset))) {
            LOG.debug(Utils.format("Adding status event for remote pipeline: '{}' in status: '{}'", new Object[]{toState.getPipelineId(), toState.getStatus()}));
         } else {
            LOG.warn(Utils.format("Cannot add status event for remote pipeline: '{}' in status: '{}'; Queue for storing pipeline state events is full", new Object[0]), toState.getPipelineId(), toState.getStatus());
         }
      }

   }

   public Collection getPipelineStateEvents() {
      List pipelineStates = new ArrayList();
      this.pipelineStateQueue.drainTo(pipelineStates);
      return pipelineStates;
   }

   public void clear() {
      this.pipelineStateQueue.clear();
   }
}
