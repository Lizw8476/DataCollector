package com.streamsets.pipeline.stage.origin.salesforce;

import com.streamsets.pipeline.lib.salesforce.Errors;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import org.cometd.bayeux.Message;
import org.cometd.bayeux.client.ClientSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceReplayExtension extends ClientSession.Extension.Adapter {
   private static final Logger LOG = LoggerFactory.getLogger(ForceReplayExtension.class);
   private static final String REPLAY = "replay";
   private final Map map;
   private final BlockingQueue entityQueue;

   public ForceReplayExtension(Map map, BlockingQueue entityQueue) {
      this.map = new HashMap(map);
      this.entityQueue = entityQueue;
   }

   public boolean rcv(ClientSession session, Message.Mutable message) {
      Object data = message.get("replay");
      if (data != null) {
         try {
            this.map.put(message.getChannel(), data);
         } catch (ClassCastException var5) {
            return false;
         }
      }

      return true;
   }

   public boolean rcvMeta(ClientSession session, Message.Mutable message) {
      switch (message.getChannel()) {
         case "/meta/handshake":
            Map ext = message.getExt(false);
            if (ext == null || ext.get("replay").equals(Boolean.FALSE)) {
               try {
                  this.entityQueue.put(message);
                  return false;
               } catch (InterruptedException var7) {
                  LOG.error(Errors.FORCE_10.getMessage(), var7);
                  Thread.currentThread().interrupt();
               }
            }
         default:
            return true;
      }
   }

   public boolean sendMeta(ClientSession session, Message.Mutable message) {
      switch (message.getChannel()) {
         case "/meta/handshake":
            message.getExt(true).put("replay", Boolean.TRUE);
            break;
         case "/meta/subscribe":
            message.getExt(true).put("replay", this.map);
      }

      return true;
   }
}
