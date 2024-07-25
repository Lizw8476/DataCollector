package com.streamsets.pipeline.stage.origin.restservice;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.http.AbstractHttpReceiverServer;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiver;
import com.streamsets.pipeline.lib.httpsource.HttpSourceConfigs;
import com.streamsets.pipeline.stage.origin.httpserver.HttpReceiverServerPush;
import java.util.concurrent.BlockingQueue;
import org.eclipse.jetty.security.SecurityHandler;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

public class RestServiceReceiverServer extends AbstractHttpReceiverServer {
   private final HttpReceiver receiver;
   private RestServiceReceiverServlet servlet;

   RestServiceReceiverServer(HttpConfigs configs, HttpReceiver receiver, BlockingQueue errorQueue) {
      super(configs, errorQueue);
      this.receiver = receiver;
   }

   public void addReceiverServlet(Stage.Context context, ServletContextHandler contextHandler) {
      this.servlet = new RestServiceReceiverServlet(context, this.receiver, this.errorQueue);
      contextHandler.addServlet(new ServletHolder(this.servlet), this.receiver.getUriPath());
      HttpSourceConfigs httpSourceConfigs = (HttpSourceConfigs)this.configs;
      SecurityHandler securityHandler = null;
      if (httpSourceConfigs.spnegoConfigBean.isSpnegoEnabled()) {
         securityHandler = HttpReceiverServerPush.getSpnegoAuthHandler(httpSourceConfigs, context);
      } else if (httpSourceConfigs.tlsConfigBean.isEnabled()) {
         securityHandler = HttpReceiverServerPush.getBasicAuthHandler(httpSourceConfigs);
      }

      if (securityHandler != null) {
         contextHandler.setSecurityHandler(securityHandler);
      }

   }

   public void setShuttingDown() {
      this.servlet.setShuttingDown();
   }
}
