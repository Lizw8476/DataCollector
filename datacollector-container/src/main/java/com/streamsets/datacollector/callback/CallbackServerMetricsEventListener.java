package com.streamsets.datacollector.callback;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsEventListener;

public final class CallbackServerMetricsEventListener extends CallbackServerEventListener implements MetricsEventListener {
   public CallbackServerMetricsEventListener(String user, String name, String rev, RuntimeInfo runtimeInfo, String callbackServerURL, String sdcClusterToken, String sdcSlaveToken) {
      super(user, name, rev, runtimeInfo, callbackServerURL, sdcClusterToken, sdcSlaveToken);
   }

   public void notification(String metrics) {
      this.callback(CallbackObjectType.METRICS, metrics);
   }
}
