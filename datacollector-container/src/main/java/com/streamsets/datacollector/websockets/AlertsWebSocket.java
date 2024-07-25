package com.streamsets.datacollector.websockets;

import com.streamsets.datacollector.alerts.AlertEventListener;
import java.util.Queue;

public class AlertsWebSocket extends BaseWebSocket implements AlertEventListener {
   public static final String TYPE = "alerts";

   public AlertsWebSocket(ListenerManager listenerManager, Queue queue) {
      super("alerts", listenerManager, queue);
   }
}
