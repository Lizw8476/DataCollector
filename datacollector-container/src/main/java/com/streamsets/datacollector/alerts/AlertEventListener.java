package com.streamsets.datacollector.alerts;

import java.util.EventListener;

public interface AlertEventListener extends EventListener {
   void notification(String var1);
}
