package com.streamsets.pipeline.lib.config;

import com.google.common.annotations.VisibleForTesting;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.ClientRequestContext;
import javax.ws.rs.client.ClientResponseContext;
import javax.ws.rs.client.ClientResponseFilter;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MovedDpmJerseyClientFilter implements ClientResponseFilter {
   private static final Logger LOG = LoggerFactory.getLogger(MovedDpmJerseyClientFilter.class);
   public static final int HTTP_PERMANENT_REDIRECT_STATUS = 308;
   public static final String HTTP_LOCATION_HEADER = "Location";
   private final DpmClientInfo clientInfo;

   public MovedDpmJerseyClientFilter(DpmClientInfo clientInfo) {
      this.clientInfo = clientInfo;
   }

   @VisibleForTesting
   public DpmClientInfo getClientInfo() {
      return this.clientInfo;
   }

   private static String extractBaseUrl(String url) {
      String baseUrl = null;
      int hostStart = url.indexOf("//");
      if (hostStart > -1) {
         hostStart += 2;
         int pathStart = url.indexOf("/", hostStart);
         if (pathStart == -1) {
            baseUrl = url;
         } else {
            baseUrl = url.substring(0, pathStart);
         }
      }

      return baseUrl;
   }

   public void filter(ClientRequestContext request, ClientResponseContext response) throws IOException {
      if (response.getStatus() == 308) {
         String newLocation = response.getHeaderString("Location");
         LOG.info("Received a MOVED_PERMANENTLY to '{}'", newLocation);
         this.clientInfo.setDpmBaseUrl(extractBaseUrl(newLocation));
         this.repeatRequest(request, response);
      }

   }

   @VisibleForTesting
   Client createClient(ClientRequestContext request) {
      return ClientBuilder.newClient(request.getConfiguration());
   }

   @VisibleForTesting
   void repeatRequest(ClientRequestContext request, ClientResponseContext response) throws IOException {
      Client client = this.createClient(request);
      String method = request.getMethod();
      MediaType mediaType = request.getMediaType();
      URI lUri = request.getUri();
      String fullPath = lUri.toURL().getFile();
      if (fullPath.startsWith("/")) {
         fullPath = fullPath.substring(1);
      }

      WebTarget resourceTarget = client.target(this.clientInfo.getDpmBaseUrl() + fullPath);
      Invocation.Builder builder = resourceTarget.request(new MediaType[]{mediaType});
      builder.headers(request.getHeaders());
      Invocation invocation;
      if (request.getEntity() == null) {
         invocation = builder.build(method);
      } else {
         invocation = builder.build(method, Entity.entity(request.getEntity(), request.getMediaType()));
      }

      Response nextResponse = invocation.invoke();
      if (nextResponse.hasEntity()) {
         response.setEntityStream((InputStream)nextResponse.readEntity(InputStream.class));
      }

      MultivaluedMap headers = response.getHeaders();
      headers.clear();
      headers.putAll(nextResponse.getStringHeaders());
      response.setStatus(nextResponse.getStatus());
   }
}
