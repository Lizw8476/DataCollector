package com.streamsets.datacollector.provisioning;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.event.client.impl.MovedDpmJerseyClientFilter;
import com.streamsets.datacollector.json.EngineHeartbeatJson;
import com.streamsets.datacollector.json.EngineHeartbeatResponseJson;
import com.streamsets.datacollector.json.EngineStartupJson;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.pipeline.api.impl.Utils;
import dev.failsafe.Failsafe;
import dev.failsafe.FailsafeException;
import dev.failsafe.RetryPolicy;
import dev.failsafe.RetryPolicyBuilder;
import java.net.SocketTimeoutException;
import java.time.temporal.ChronoUnit;
import javax.net.ssl.SSLHandshakeException;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.ResponseProcessingException;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status.Family;
import org.glassfish.jersey.client.ClientConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProvisioningRestClient {
   private static final Logger LOG = LoggerFactory.getLogger(ProvisioningRestClient.class);
   private static final String STARTUP_PATH = "provisioning/rest/v1/csp/engine/startup";
   private static final String HEARTBEAT_PATH = "provisioning/rest/v1/csp/engine/heartbeat";
   private static final int MAX_RETRIES = 3;
   private static final RetryPolicy<Object> RETRY_POLICY;
   private final RuntimeInfo runtimeInfo;

   public ProvisioningRestClient(RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
   }

   private DpmClientInfo getDpmClientInfo() {
      return (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
   }

   @VisibleForTesting
   protected Client getClient() {
      ClientConfig clientConfig = new ClientConfig();
      clientConfig.register(new MovedDpmJerseyClientFilter(this.getDpmClientInfo()));
      return ClientBuilder.newClient(clientConfig);
   }

   private Object post(String path, Entity postData, Class responseClass) throws RestException {
      try {
         return Failsafe.with(RETRY_POLICY, new RetryPolicy[0]).get(() -> {
            return this.doPost(path, postData, responseClass);
         });
      } catch (FailsafeException var6) {
         Throwable realException = var6.getCause();
         if (realException instanceof RestException) {
            throw (RestException)realException;
         } else {
            throw new RestException(var6);
         }
      }
   }

   private Object doPost(String path, Entity postData, Class responseClass) throws RestException, RetriableRestException {
      String url = this.getDpmClientInfo().getDpmBaseUrl() + path;
      WebTarget target = ((Client)((Client)this.getClient().property("jersey.config.client.connectTimeout", 30000)).property("jersey.config.client.readTimeout", 30000)).target(url);
      Invocation.Builder builder = target.request();
      builder.header("X-Requested-By", "SDC");
      this.getDpmClientInfo().getHeaders().forEach((key, value) -> {
         builder.header(key, value.trim());
      });

      Throwable innerException;
      Response response;
      try {
         response = builder.post(postData);

         Object var17;
         label76: {
            try {
               if (response.getStatusInfo().getFamily() != Family.SUCCESSFUL) {
                  String errorMessage = this.requireNonNullOrElse((String)response.readEntity(String.class), "reason not provided");
                  throw new RetriableRestException("Failed to call {} - HTTP {}: {}", new Object[]{url, response.getStatus(), errorMessage});
               }

               if (responseClass != null) {
                  var17 = response.readEntity(responseClass);
                  break label76;
               }

               innerException = null;
            } catch (Throwable var12) {
               if (response != null) {
                  try {
                     response.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }
               }

               throw var12;
            }

            if (response != null) {
               response.close();
            }

            return innerException;
         }

         if (response != null) {
            response.close();
         }

         return var17;
      } catch (WebApplicationException var13) {
         response = var13.getResponse();
         Response.Status.Family responseStatusFamily = Family.familyOf(response.getStatus());
         if (responseStatusFamily == Family.SERVER_ERROR) {
            throw new RetriableRestException("Error from web application issuing request for {} - HTTP {}: {}", new Object[]{url, response.getStatus(), var13.getMessage()});
         } else {
            String errorMessage = this.requireNonNullOrElse((String)response.readEntity(String.class), "reason not provided");
            throw new RestException("Error issuing request for {} - HTTP {}: {}", new Object[]{url, response.getStatus(), errorMessage});
         }
      } catch (ResponseProcessingException var14) {
         response = var14.getResponse();
         throw new RestException("Error processing response for {} - HTTP {}: {}", new Object[]{url, response.getStatus(), var14.getMessage()});
      } catch (ProcessingException var15) {
         innerException = var15.getCause();
         if (innerException instanceof SocketTimeoutException) {
            throw new RetriableRestException("Socket timeout issuing request for {} - {}", new Object[]{url, innerException.getMessage(), innerException});
         } else if (innerException instanceof SSLHandshakeException) {
            throw new RestException("SSL Exception issuing request for {} - {}", new Object[]{url, innerException.getMessage(), innerException});
         } else {
            throw new RestException("Error processing response for {} - {}", new Object[]{url, var15.getMessage()});
         }
      }
   }

   private String requireNonNullOrElse(String message, String orElse) {
      return message != null ? message : orElse;
   }

   public void startup(EngineStartupJson json) throws RestException {
      this.post("provisioning/rest/v1/csp/engine/startup", Entity.json(json), null);
   }

   public EngineHeartbeatResponseJson heartbeat(EngineHeartbeatJson json) throws RestException {
      return (EngineHeartbeatResponseJson)this.post("provisioning/rest/v1/csp/engine/heartbeat", Entity.json(json), EngineHeartbeatResponseJson.class);
   }

   static {
      RETRY_POLICY = (RetryPolicy<Object>) RetryPolicy.builder().handle(RetriableRestException.class).withMaxAttempts(3).withBackoff(2L, 30L, ChronoUnit.SECONDS)
              .onFailedAttempt(e -> {
              LOG.error(Utils.format("Failed attempt {}/{}: {}",
              new Object[]{e.getAttemptCount(), 3,
                      e.getLastFailure().getMessage()}), e.getLastFailure());
              }).onFailure((e) -> {
                 LOG.error("Failed all attempts: giving up for now");
              }).build();

//      RETRY_POLICY = ((RetryPolicyBuilder)((RetryPolicyBuilder)RetryPolicy.builder().handle(RetriableRestException.class)).withMaxAttempts(3).withBackoff(2L, 30L, ChronoUnit.SECONDS).onFailedAttempt((e) -> {
//         LOG.error(Utils.format("Failed attempt {}/{}: {}",
//                 new Object[]{e.getAttemptCount(), 3,
//                         e.getLastException().getMessage()}), e.getLastException());
//      }).onFailure((e) -> {
//         LOG.error("Failed all attempts: giving up for now");
//      })).build();
   }

   public static class RestException extends Exception {
      public RestException(String message, Object... params) {
         super(Utils.format(message, params));
      }

      public RestException(Exception cause) {
         super(cause);
      }
   }

   public static class RetriableRestException extends RestException {
      public RetriableRestException(String message, Object... params) {
         super(message, params);
      }
   }
}
