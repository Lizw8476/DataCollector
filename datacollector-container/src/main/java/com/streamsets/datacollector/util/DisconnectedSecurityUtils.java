package com.streamsets.datacollector.util;

import com.streamsets.datacollector.event.dto.DisconnectedSsoCredentialsEvent;
import com.streamsets.datacollector.event.handler.remote.RemoteEventHandlerTask;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import java.io.IOException;
import java.io.OutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DisconnectedSecurityUtils {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteEventHandlerTask.class);

   public static void writeDisconnectedCredentials(DataStore dataStore, DisconnectedSsoCredentialsEvent disconnectedSsoCredentialsEvent) {
      try {
         OutputStream os = dataStore.getOutputStream();

         try {
            ObjectMapperFactory.get().writeValue(os, disconnectedSsoCredentialsEvent);
            dataStore.commit(os);
         } catch (Throwable var11) {
            if (os != null) {
               try {
                  os.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (os != null) {
            os.close();
         }
      } catch (IOException var12) {
         LOG.warn("Disconnected credentials maybe out of sync, could not write to '{}': {}", new Object[]{dataStore.getFile(), var12.toString(), var12});
      } finally {
         dataStore.release();
      }

   }
}
