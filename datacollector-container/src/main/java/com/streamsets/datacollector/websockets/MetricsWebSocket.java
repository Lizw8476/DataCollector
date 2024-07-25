package com.streamsets.datacollector.websockets;

import com.streamsets.datacollector.metrics.MetricsEventListener;
import java.util.Queue;

public class MetricsWebSocket extends BaseWebSocket implements MetricsEventListener {
   public static final String TYPE = "metrics";

   public MetricsWebSocket(ListenerManager listenerManager, Queue queue) {
      super("metrics", listenerManager, queue);
   }
}
