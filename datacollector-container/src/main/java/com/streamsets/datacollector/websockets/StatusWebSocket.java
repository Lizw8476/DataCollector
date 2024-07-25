package com.streamsets.datacollector.websockets;

import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import java.util.Map;
import java.util.Queue;

public class StatusWebSocket extends BaseWebSocket implements StateEventListener {
   public static final String TYPE = "status";

   public StatusWebSocket(ListenerManager listenerManager, Queue queue) {
      super("status", listenerManager, queue);
   }

   public void onStateChange(PipelineState fromState, PipelineState toState, String toStateJson, ThreadUsage threadUsage, Map offset) {
      this.notification(toStateJson);
   }
}
