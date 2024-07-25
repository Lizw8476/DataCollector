package com.streamsets.datacollector.metrics;

import java.util.EventListener;

public interface MetricsEventListener extends EventListener {
   void notification(String var1);
}
