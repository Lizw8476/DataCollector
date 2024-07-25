package com.streamsets.pipeline.stage.origin.coapserver;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import org.eclipse.californium.core.CoapResource;
import org.eclipse.californium.core.coap.CoAP.ResponseCode;
import org.eclipse.californium.core.server.resources.CoapExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CoapReceiverResource extends CoapResource {
   private static final Logger LOG = LoggerFactory.getLogger(CoapReceiverResource.class);
   private CoapReceiver receiver;
   private final BlockingQueue errorQueue;
   private final Meter errorRequestMeter;
   private final Meter requestMeter;
   private final Timer requestTimer;
   private volatile boolean shuttingDown;

   CoapReceiverResource(Stage.Context context, CoapReceiver receiver, BlockingQueue errorQueue) {
      super(receiver.getResourceName());
      this.getAttributes().setTitle(receiver.getResourceName());
      this.receiver = receiver;
      this.errorQueue = errorQueue;
      this.errorRequestMeter = context.createMeter("errorRequests");
      this.requestMeter = context.createMeter("requests");
      this.requestTimer = context.createTimer("requests");
   }

   public void handleGET(CoapExchange exchange) {
      this.handle(exchange);
   }

   public void handlePOST(CoapExchange exchange) {
      this.handle(exchange);
   }

   public void handlePUT(CoapExchange exchange) {
      this.handle(exchange);
   }

   public void handle(CoapExchange exchange) {
      if (this.shuttingDown) {
         LOG.debug("Shutting down, discarding incoming request from '{}'", exchange.getSourceAddress());
         exchange.respond(ResponseCode.SERVICE_UNAVAILABLE);
      } else {
         long start = System.currentTimeMillis();
         LOG.debug("Request accepted from '{}'", exchange.getSourceAddress());

         try {
            if (this.receiver.process(exchange.getRequestPayload())) {
               exchange.respond(ResponseCode.VALID);
               exchange.accept();
               this.requestMeter.mark();
            } else {
               exchange.respond(ResponseCode.INTERNAL_SERVER_ERROR);
               exchange.accept();
               this.errorRequestMeter.mark();
            }
         } catch (IOException var8) {
            exchange.reject();
            this.errorQueue.offer(var8);
            this.errorRequestMeter.mark();
         } finally {
            this.requestTimer.update(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
         }
      }

   }

   void setShuttingDown() {
      this.shuttingDown = true;
   }
}
