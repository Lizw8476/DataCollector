package com.streamsets.pipeline.stage.origin.coapserver;

import com.streamsets.pipeline.api.Stage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.BlockingQueue;
import org.eclipse.californium.core.CoapServer;
import org.eclipse.californium.core.server.resources.Resource;
import org.eclipse.californium.elements.config.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CoapReceiverServer {
   private static final Logger LOG = LoggerFactory.getLogger(CoapReceiverServer.class);
   private CoapServerConfigs coAPServerConfigs;
   private final CoapReceiver receiver;
   private final BlockingQueue errorQueue;
   private CoapServer coapServer;
   private CoapReceiverResource coapReceiverResource;

   CoapReceiverServer(CoapServerConfigs coAPServerConfigs, CoapReceiver receiver, BlockingQueue errorQueue) {
      this.coAPServerConfigs = coAPServerConfigs;
      this.receiver = receiver;
      this.errorQueue = errorQueue;
   }

   public List init(Stage.Context context) {
      List issues = new ArrayList();
      Configuration config = new Configuration();
      Properties properties = new Properties();
      properties.setProperty("DEDUPLICATOR", "NO_DEDUPLICATOR");
      properties.setProperty("PROTOCOL_STAGE_THREAD_COUNT", String.valueOf(this.coAPServerConfigs.maxConcurrentRequests));
      properties.setProperty("NETWORK_STAGE_RECEIVER_THREAD_COUNT", String.valueOf(this.coAPServerConfigs.maxConcurrentRequests));
      if (this.coAPServerConfigs.networkConfigs != null) {
         Iterator var5 = this.coAPServerConfigs.networkConfigs.keySet().iterator();

         while(var5.hasNext()) {
            String key = (String)var5.next();
            properties.setProperty(key, String.valueOf(this.coAPServerConfigs.networkConfigs.get(key)));
         }
      }

      config.add(properties);
      this.coapServer = new CoapServer(config, new int[]{this.coAPServerConfigs.port});
      this.coapReceiverResource = new CoapReceiverResource(context, this.receiver, this.errorQueue);
      this.coapServer.add(new Resource[]{this.coapReceiverResource});
      this.coapServer.start();
      return issues;
   }

   public void destroy() {
      LOG.debug("Shutting down, port '{}'", this.coAPServerConfigs.port);
      if (this.coapServer != null) {
         this.coapReceiverResource.setShuttingDown();
         this.coapServer.stop();
         this.coapServer = null;
      }

   }
}
