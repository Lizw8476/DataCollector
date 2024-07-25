package com.streamsets.pipeline.stage.origin.websocketserver;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeRequest;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeResponse;
import org.eclipse.jetty.websocket.servlet.WebSocketCreator;
import org.eclipse.jetty.websocket.servlet.WebSocketServlet;
import org.eclipse.jetty.websocket.servlet.WebSocketServletFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebSocketReceiverServlet extends WebSocketServlet implements WebSocketCreator {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketReceiverServlet.class);
   private final WebSocketReceiver receiver;
   private final BlockingQueue errorQueue;
   private final Meter invalidRequestMeter;
   private final Meter errorRequestMeter;
   private final Meter requestMeter;
   private final Timer requestTimer;
   private volatile boolean shuttingDown;

   WebSocketReceiverServlet(Stage.Context context, WebSocketReceiver receiver, BlockingQueue errorQueue) {
      this.receiver = receiver;
      this.errorQueue = errorQueue;
      this.invalidRequestMeter = context.createMeter("invalidRequests");
      this.errorRequestMeter = context.createMeter("errorRequests");
      this.requestMeter = context.createMeter("requests");
      this.requestTimer = context.createTimer("requests");
   }

   WebSocketReceiver getReceiver() {
      return this.receiver;
   }

   public void configure(WebSocketServletFactory webSocketServletFactory) {
      webSocketServletFactory.getPolicy().setIdleTimeout((long)this.receiver.getIdleTimeout());
      webSocketServletFactory.setCreator(this);
   }

   public Object createWebSocket(ServletUpgradeRequest req, ServletUpgradeResponse res) {
      String requester = req.getRemoteAddress() + ":" + req.getRemotePort();
      if (this.isShuttingDown()) {
         LOG.debug("Shutting down, discarding incoming request from '{}'", requester);
         res.setStatusCode(410);
         return null;
      } else {
         try {
            if (this.validateRequest(req, res)) {
               LOG.debug("Request accepted from '{}'", requester);
               return new WebSocketReceiverSocket(requester, this.receiver, this.errorQueue, this.requestMeter, this.invalidRequestMeter, this.errorRequestMeter, this.requestTimer);
            }
         } catch (Exception var7) {
            Exception ex = var7;
            this.errorQueue.offer(var7);
            this.errorRequestMeter.mark();
            LOG.warn("Error while processing request payload from '{}': {}", new Object[]{requester, var7.toString(), var7});

            try {
               res.sendError(500, ex.toString());
            } catch (IOException var6) {
               LOG.warn("Error while sending WebSocket error message: {}", var7.toString(), var7);
            }
         }

         this.invalidRequestMeter.mark();
         return null;
      }
   }

   private boolean validateRequest(ServletUpgradeRequest req, ServletUpgradeResponse res) throws IOException {
      return this.validateAppId(req, res) && this.getReceiver().validate(req, res);
   }

   private boolean validateAppId(ServletUpgradeRequest req, ServletUpgradeResponse res) throws IOException {
      boolean valid = false;
      String ourAppId = null;

      try {
         ourAppId = this.getReceiver().getAppId().get();
      } catch (StageException var9) {
         throw new IOException("Cant resolve credential value", var9);
      }

      String requester = req.getRemoteAddress() + ":" + req.getRemotePort();
      String reqAppId = req.getHeader("X-SDC-APPLICATION-ID");
      if (reqAppId == null && this.receiver.isAppIdViaQueryParamAllowed()) {
         Map parameterMap = req.getParameterMap();
         if (parameterMap != null && parameterMap.containsKey("sdcApplicationId")) {
            List values = (List)parameterMap.get("sdcApplicationId");
            if (values != null && !values.isEmpty()) {
               reqAppId = (String)values.get(0);
            }
         }
      }

      if (reqAppId == null) {
         List subProtocols = req.getSubProtocols();
         if (subProtocols != null && subProtocols.contains(ourAppId)) {
            reqAppId = ourAppId;
            res.setAcceptedSubProtocol(ourAppId);
         }
      }

      if (reqAppId == null) {
         LOG.warn("Request from '{}' missing appId, rejected", requester);
         res.sendError(403, "Missing 'appId'");
      } else if (!ourAppId.equals(reqAppId)) {
         LOG.warn("Request from '{}' invalid appId '{}', rejected", requester, reqAppId);
         res.sendError(403, "Invalid 'appId'");
      } else {
         valid = true;
      }

      return valid;
   }

   private boolean isShuttingDown() {
      return this.shuttingDown;
   }

   void setShuttingDown() {
      this.shuttingDown = true;
   }
}
