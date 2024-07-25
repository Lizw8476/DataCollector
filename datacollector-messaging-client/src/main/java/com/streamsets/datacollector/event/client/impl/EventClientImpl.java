package com.streamsets.datacollector.event.client.impl;

import com.streamsets.datacollector.event.client.api.EventClient;
import com.streamsets.datacollector.event.client.api.EventException;
import com.streamsets.datacollector.event.dto.Event;
import com.streamsets.datacollector.event.json.ClientEventJson;
import com.streamsets.datacollector.event.json.ServerEventJson;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.pipeline.api.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.Response;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.filter.EncodingFilter;
import org.glassfish.jersey.message.GZipEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventClientImpl implements EventClient {
   private static final Logger LOG = LoggerFactory.getLogger(EventClientImpl.class);
   private final Configuration conf;
   private final Supplier dpmClientInfoSupplier;
   public static final String EVENT_CONNECT_TIMEOUT = "event.connect.timeout";
   public static final String EVENT_READ_TIMEOUT = "event.read.timeout";
   public static final int EVENT_CONNECT_TIMEOUT_DEFAULT = 10000;
   public static final int EVENT_READ_TIMEOUT_DEFAULT = 60000;

   public EventClientImpl(Configuration conf, Supplier clientInfoSupplier) {
      this.conf = conf;
      this.dpmClientInfoSupplier = clientInfoSupplier;
   }

   private Client getRestClient() {
      DpmClientInfo clientInfo = (DpmClientInfo)this.dpmClientInfoSupplier.get();
      ClientConfig clientConfig = (new ClientConfig()).property("jersey.config.client.connectTimeout", this.conf.get("event.connect.timeout", 10000)).property("jersey.config.client.readTimeout", this.conf.get("event.read.timeout", 60000));
      clientConfig.register(new MovedDpmJerseyClientFilter(clientInfo));
      return ClientBuilder.newClient(clientConfig);
   }

   public List<ServerEventJson> submit(
           String path,
           Map<String, String> queryParams,
           Map<String, String> headerParams,
           boolean compression,
           List<ClientEventJson> clientEventJson) throws EventException {
      Client client = this.getRestClient();
      if (compression) {
         client.register(GZipEncoder.class);
         client.register(EncodingFilter.class);
      }

      WebTarget target = client.target(((DpmClientInfo)this.dpmClientInfoSupplier.get()).getDpmBaseUrl() + path);

      Map.Entry entry;
      for(Iterator var8 = queryParams.entrySet().iterator(); var8.hasNext(); target = target.queryParam((String)entry.getKey(), new Object[]{entry.getValue()})) {
         entry = (Map.Entry)var8.next();
      }

      Invocation.Builder builder = target.request();

      Iterator var17;
      for(var17 = headerParams.entrySet().iterator(); var17.hasNext(); builder = builder.header((String)entry.getKey(), this.removeNewLine((String)entry.getValue()))) {
         entry = (Map.Entry)var17.next();
      }

      builder.header("X-Requested-By", "SDC");

      for(var17 = ((DpmClientInfo)this.dpmClientInfoSupplier.get()).getHeaders().entrySet().iterator(); var17.hasNext(); builder = builder.header((String)entry.getKey(), this.removeNewLine((String)entry.getValue()))) {
         entry = (Map.Entry)var17.next();
      }

      Response response = null;

      List var19;
      try {
         response = builder.post(Entity.json(clientEventJson));
         if (response.getStatus() != 200) {
            throw new EventException(Utils.format("Failed : {} HTTP error code : {} Reason: {} Body: {}", new Object[]{path, response.getStatus(), response.getStatusInfo().getReasonPhrase(), response.hasEntity() ? response.readEntity(String.class) : ""}));
         }

         var19 = (List)response.readEntity(new GenericType() {
         });
      } catch (Exception var14) {
         if (clientEventJson != null) {
            LOG.error(Utils.format("Failed to read response for {}. Events: {}", new Object[]{path, clientEventJson.stream().map(ClientEventJson::getEventId).collect(Collectors.toList())}), var14);
         }

         throw new EventException(Utils.format("Failed to read response for {} : {}", new Object[]{path, var14}));
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return var19;
   }

   private void _submitSync(String path, Map queryParams, Map headerParams, Object entity, long retryAttempts) {
      WebTarget webTarget = this.getRestClient().target(((DpmClientInfo)this.dpmClientInfoSupplier.get()).getDpmBaseUrl() + path);
      int delaySecs = 1;
      int attempts = 0;

      while((long)attempts < retryAttempts || retryAttempts == -1L) {
         if (attempts > 0) {
            delaySecs *= 2;
            delaySecs = Math.min(delaySecs, 60);
            LOG.warn("Post attempt '{}', waiting for '{}' seconds before retrying sending sync events ...", attempts, delaySecs);
            sleep(delaySecs);
         }

         ++attempts;
         Response response = null;

         try {
            Map.Entry entry;
            for(Iterator var11 = queryParams.entrySet().iterator(); var11.hasNext(); webTarget = webTarget.queryParam((String)entry.getKey(), new Object[]{entry.getValue()})) {
               entry = (Map.Entry)var11.next();
            }

            Invocation.Builder builder = webTarget.request();

            Iterator var20;
            for(var20 = headerParams.entrySet().iterator(); var20.hasNext(); builder = builder.header((String)entry.getKey(), this.removeNewLine((String)entry.getValue()))) {
               entry = (Map.Entry)var20.next();
            }

            builder.header("X-Requested-By", "SDC");

            for(var20 = ((DpmClientInfo)this.dpmClientInfoSupplier.get()).getHeaders().entrySet().iterator(); var20.hasNext(); builder = builder.header((String)entry.getKey(), this.removeNewLine((String)entry.getValue()))) {
               entry = (Map.Entry)var20.next();
            }

            response = entity != null ? builder.post(Entity.json(entity)) : builder.post(null);
            if (response.getStatus() == 200) {
               return;
            }

            if (response.getStatus() == 503) {
               LOG.warn("Error writing DPM, Service unavailable");
            } else {
               String responseMessage = (String)response.readEntity(String.class);
               LOG.error(Utils.format("Error writing to DPM: {}, status code: {}", new Object[]{responseMessage, response.getStatus()}));
            }
         } catch (Exception var17) {
            LOG.error(Utils.format("Error writing to DPM: {}", new Object[]{var17.toString()}), var17);
         } finally {
            if (response != null) {
               response.close();
            }

         }
      }

      LOG.error("Unable to write events to DPM after {} attempts", retryAttempts);
   }

   public void submit(String path, Map queryParams, Map headerParams, List sdcMetricsJsons, long retryAttempts) {
      this._submitSync(path, queryParams, headerParams, sdcMetricsJsons, retryAttempts);
   }

   public void sendSyncEvents(String path, Map queryParams, Map headerParams, Event event, long retryAttempts) {
      this._submitSync(path, queryParams, headerParams, event, retryAttempts);
   }

   private static void sleep(int secs) {
      try {
         Thread.sleep((long)(secs * 1000));
      } catch (InterruptedException var3) {
         String msg = "Interrupted while attempting to send events to DPM";
         LOG.error(msg);
         throw new RuntimeException(msg, var3);
      }
   }

   public String removeNewLine(String original) {
      return original.replaceAll("(\\r|\\n)", "");
   }
}
