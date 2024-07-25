package com.streamsets.pipeline.stage.origin.websocketserver;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.WebSocketAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebSocketReceiverSocket extends WebSocketAdapter {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketReceiverSocket.class);
   private final String requester;
   private final WebSocketReceiver receiver;
   private final BlockingQueue errorQueue;
   private final Meter invalidRequestMeter;
   private final Meter errorRequestMeter;
   private final Meter requestMeter;
   private final Timer requestTimer;
   private Session session;

   public WebSocketReceiverSocket(String requester, WebSocketReceiver receiver, BlockingQueue errorQueue, Meter requestMeter, Meter invalidRequestMeter, Meter errorRequestMeter, Timer requestTimer) {
      this.requester = requester;
      this.receiver = receiver;
      this.errorQueue = errorQueue;
      this.requestMeter = requestMeter;
      this.invalidRequestMeter = invalidRequestMeter;
      this.errorRequestMeter = errorRequestMeter;
      this.requestTimer = requestTimer;
   }

   WebSocketReceiver getReceiver() {
      return this.receiver;
   }

   public void onWebSocketBinary(byte[] payload, int offset, int len) {
      long start = System.currentTimeMillis();

      try {
         LOG.debug("Processing request from '{}'", this.requester);
         if (this.getReceiver().process(this.session, payload, offset, len)) {
            this.requestMeter.mark();
         } else {
            this.errorRequestMeter.mark();
         }
      } catch (IOException var10) {
         this.errorQueue.offer(var10);
         this.errorRequestMeter.mark();
         LOG.warn("Error while processing request payload from '{}': {}", new Object[]{this.requester, var10.toString(), var10});
      } finally {
         this.requestTimer.update(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
      }

   }

   public void onWebSocketText(String message) {
      long start = System.currentTimeMillis();

      try {
         LOG.debug("Processing request from '{}'", this.requester);
         this.getReceiver().process(this.session, message);
         this.requestMeter.mark();
      } catch (IOException var8) {
         this.errorQueue.offer(var8);
         this.errorRequestMeter.mark();
         LOG.warn("Error while processing request payload from '{}': {}", new Object[]{this.requester, var8.toString(), var8});
      } finally {
         this.requestTimer.update(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
      }

   }

   public void onWebSocketClose(int statusCode, String reason) {
      super.onWebSocketClose(statusCode, reason);
   }

   public void onWebSocketConnect(Session sess) {
      this.session = sess;
      super.onWebSocketConnect(sess);
   }

   public void onWebSocketError(Throwable cause) {
      this.errorRequestMeter.mark();
      LOG.warn("Error while processing request payload from '{}': {}", this.requester, cause.getMessage());
   }
}
