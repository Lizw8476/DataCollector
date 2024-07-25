package com.streamsets.datacollector.websockets;

import com.streamsets.datacollector.alerts.AlertEventListener;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsEventListener;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.websocket.api.WebSocketException;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeRequest;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeResponse;
import org.eclipse.jetty.websocket.servlet.WebSocketCreator;
import org.eclipse.jetty.websocket.servlet.WebSocketServlet;
import org.eclipse.jetty.websocket.servlet.WebSocketServletFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SDCWebSocketServlet extends WebSocketServlet implements WebSocketCreator {
   private static final Logger LOG = LoggerFactory.getLogger(SDCWebSocketServlet.class);
   private final Configuration config;
   private final RuntimeInfo runtimeInfo;
   private final EventListenerManager eventListenerManager;
   private BlockingQueue queue;
   private ScheduledExecutorService executorService;
   public static final String MAX_WEB_SOCKETS_CONCURRENT_REQUESTS_KEY = "max.webSockets.concurrent.requests";
   public static final int MAX_WEB_SOCKETS_CONCURRENT_REQUESTS_DEFAULT = 50;
   protected static volatile int webSocketClients;

   public SDCWebSocketServlet(Configuration configuration, RuntimeInfo runtimeInfo, EventListenerManager eventListenerManager) {
      this.config = configuration;
      this.runtimeInfo = runtimeInfo;
      this.eventListenerManager = eventListenerManager;
   }

   public void init() throws ServletException {
      super.init();
      this.queue = new ArrayBlockingQueue(10000);
      this.executorService = new SafeScheduledExecutorService(1, "WebSocket");
      this.executorService.submit(new Runnable() {
         public void run() {
            while(!SDCWebSocketServlet.this.executorService.isShutdown()) {
               try {
                  WebSocketMessage message = (WebSocketMessage)SDCWebSocketServlet.this.queue.poll(100L, TimeUnit.MILLISECONDS);
                  if (message != null) {
                     message.send();
                  }
               } catch (InterruptedException var2) {
               } catch (WebSocketException | IOException var3) {
                  SDCWebSocketServlet.LOG.warn("Failed to send WebSocket message: {}", var3.toString(), var3);
               }
            }

         }
      });
   }

   public void destroy() {
      this.executorService.shutdownNow();
      super.destroy();
   }

   public void configure(WebSocketServletFactory factory) {
      factory.getPolicy().setIdleTimeout(7200000L);
      factory.setCreator(this);
   }

   public Object createWebSocket(ServletUpgradeRequest req, ServletUpgradeResponse resp) {
      HttpServletRequest httpRequest = req.getHttpServletRequest();
      String webSocketType = httpRequest.getParameter("type");
      final String pipelineName = httpRequest.getParameter("pipelineName");
      if (webSocketType != null) {
         switch (webSocketType) {
            case "log":
               return new LogMessageWebSocket(this.config, this.runtimeInfo);
            case "status":
               return new StatusWebSocket(new ListenerManager<StateEventListener>() {
                  public void register(StateEventListener listener) {
                     SDCWebSocketServlet.this.eventListenerManager.addStateEventListener(listener);
                  }

                  public void unregister(StateEventListener listener) {
                     SDCWebSocketServlet.this.eventListenerManager.removeStateEventListener(listener);
                  }
               }, this.queue);
            case "metrics":
               return new MetricsWebSocket(new ListenerManager<MetricsEventListener>() {
                  public void register(MetricsEventListener listener) {
                     SDCWebSocketServlet.this.eventListenerManager.addMetricsEventListener(pipelineName, listener);
                  }

                  public void unregister(MetricsEventListener listener) {
                     SDCWebSocketServlet.this.eventListenerManager.removeMetricsEventListener(pipelineName, listener);
                  }
               }, this.queue);
            case "alerts":
               return new AlertsWebSocket(new ListenerManager<AlertEventListener>() {
                  public void register(AlertEventListener listener) {
                     SDCWebSocketServlet.this.eventListenerManager.addAlertEventListener(listener);
                  }

                  public void unregister(AlertEventListener listener) {
                     SDCWebSocketServlet.this.eventListenerManager.removeAlertEventListener(listener);
                  }
               }, this.queue);
         }
      }

      return null;
   }

   protected void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
      Class var3 = SDCWebSocketServlet.class;
      synchronized(SDCWebSocketServlet.class) {
         int maxClients = this.config.get("max.webSockets.concurrent.requests", 50);
         if (webSocketClients >= maxClients) {
            response.sendError(400, "Maximum WebSockets concurrent connections reached - " + webSocketClients);
            return;
         }

         ++webSocketClients;
      }

      String webSocketType = request.getParameter("type");
      if (webSocketType != null) {
         switch (webSocketType) {
            case "log":
               if (!request.isUserInRole("admin") && !request.isUserInRole("manager") && !request.isUserInRole("creator") && !request.isUserInRole("datacollector:admin") && !request.isUserInRole("datacollector:manager") && !request.isUserInRole("datacollector:creator")) {
                  response.sendError(403);
               } else {
                  super.service(request, response);
               }
               break;
            case "status":
            case "metrics":
            case "alerts":
               super.service(request, response);
               break;
            default:
               response.sendError(403);
         }
      }

   }
}
