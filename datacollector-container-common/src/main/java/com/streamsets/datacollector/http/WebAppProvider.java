package com.streamsets.datacollector.http;

import com.streamsets.datacollector.util.Configuration;
import org.eclipse.jetty.servlet.ServletContextHandler;

public interface WebAppProvider {
   Configuration getAppConfiguration();

   ServletContextHandler get();

   void postStart();
}
