package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.Stage;
import java.util.concurrent.BlockingQueue;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

public class HttpReceiverServer extends AbstractHttpReceiverServer {
   private final HttpReceiver receiver;
   private HttpReceiverServlet servlet;

   public HttpReceiverServer(HttpConfigs configs, HttpReceiver receiver, BlockingQueue errorQueue) {
      super(configs, errorQueue);
      this.receiver = receiver;
   }

   public void addReceiverServlet(Stage.Context context, ServletContextHandler contextHandler) {
      this.servlet = new HttpReceiverServlet(context, this.receiver, this.errorQueue);
      contextHandler.addServlet(new ServletHolder(this.servlet), this.receiver.getUriPath());
   }

   public void setShuttingDown() {
      this.servlet.setShuttingDown();
   }
}
