package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.http.AbstractHttpReceiverServer;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import java.util.concurrent.BlockingQueue;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

public class WebSocketReceiverServer extends AbstractHttpReceiverServer {
   private final WebSocketReceiver receiver;
   private WebSocketReceiverServlet servlet;

   WebSocketReceiverServer(HttpConfigs configs, WebSocketReceiver receiver, BlockingQueue errorQueue) {
      super(configs, errorQueue);
      this.receiver = receiver;
   }

   public void addReceiverServlet(Stage.Context context, ServletContextHandler contextHandler) {
      this.servlet = new WebSocketReceiverServlet(context, this.receiver, this.errorQueue);
      contextHandler.addServlet(new ServletHolder(this.servlet), this.receiver.getUriPath());
   }

   public void setShuttingDown() {
      this.servlet.setShuttingDown();
   }
}
