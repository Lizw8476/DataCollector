package com.streamsets.datacollector.http;

import org.eclipse.jetty.servlet.ServletContextHandler;

public abstract class ContextConfigurator {
   public abstract void init(ServletContextHandler var1);

   public void start() {
   }

   public void stop() {
   }
}
