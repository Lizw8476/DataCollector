package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.config.HttpMethod;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.gateway.GatewayInfo;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.InputStream;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.HEAD;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

public abstract class GatewayBaseResource {
   private static final String GATEWAY_SECRET = "GATEWAY_SECRET";
   protected RuntimeInfo runtimeInfo;
   protected Manager manager;
   protected PipelineStoreTask store;

   @Path("/{subResources: .*}")
   @GET
   public Response handleGetRequests(@PathParam("subResources") String subResources, @Context HttpServletRequest request, @Context UriInfo uriInfo, @Context HttpHeaders httpheaders) throws PipelineException {
      return this.proxyRequest(subResources, request, uriInfo, HttpMethod.GET, httpheaders, null);
   }

   @Path("/{subResources: .*}")
   @POST
   public Response handlePostRequests(@PathParam("subResources") String subResources, @Context HttpServletRequest request, @Context UriInfo uriInfo, @Context HttpHeaders httpheaders, InputStream inputStream) throws PipelineException {
      return this.proxyRequest(subResources, request, uriInfo, HttpMethod.POST, httpheaders, inputStream);
   }

   @Path("/{subResources: .*}")
   @PUT
   public Response handlePutRequests(@PathParam("subResources") String subResources, @Context HttpServletRequest request, @Context UriInfo uriInfo, @Context HttpHeaders httpheaders, InputStream inputStream) throws PipelineException {
      return this.proxyRequest(subResources, request, uriInfo, HttpMethod.PUT, httpheaders, inputStream);
   }

   @Path("/{subResources: .*}")
   @DELETE
   public Response handleDeleteRequests(@PathParam("subResources") String subResources, @Context HttpServletRequest request, @Context UriInfo uriInfo, @Context HttpHeaders httpheaders) throws PipelineException {
      return this.proxyRequest(subResources, request, uriInfo, HttpMethod.DELETE, httpheaders, null);
   }

   @Path("/{subResources: .*}")
   @HEAD
   public Response handleHeadRequests(@PathParam("subResources") String subResources, @Context HttpServletRequest request, @Context UriInfo uriInfo, @Context HttpHeaders httpheaders) throws PipelineException {
      return this.proxyRequest(subResources, request, uriInfo, HttpMethod.HEAD, httpheaders, null);
   }

   private Response proxyRequest(String subResources, HttpServletRequest httpServletRequest, UriInfo uriInfo, HttpMethod httpMethod, HttpHeaders httpheaders, InputStream inputStream) throws PipelineException {
      String serviceName = subResources.split("/")[0];
      GatewayInfo gatewayInfo = this.runtimeInfo.getApiGateway(serviceName);
      Utils.checkState(gatewayInfo != null, Utils.format("No entry found in the gateway registry for the service name: {}", new Object[]{serviceName}));
      this.validateRequest(gatewayInfo);
      String resourceUrl = gatewayInfo.getServiceUrl() + this.getBaseUrlPath() + uriInfo.getPath();
      if (httpServletRequest.getQueryString() != null) {
         resourceUrl = resourceUrl + "?" + httpServletRequest.getQueryString();
      }

      WebTarget target = ClientBuilder.newClient().target(resourceUrl);
      Invocation.Builder request = target.request();
      httpheaders.getRequestHeaders().forEach((k, l) -> {
         l.forEach((v) -> {
            request.header(k, v);
         });
      });
      request.header("GATEWAY_SECRET", gatewayInfo.getSecret());
      String contentType = (String)httpheaders.getRequestHeaders().getFirst("Content-Type");
      if (contentType == null) {
         contentType = "text/plain";
      }

      httpheaders.getCookies().forEach((k, v) -> {
         request.cookie(k, v.getValue());
      });
      switch (httpMethod) {
         case GET:
            return request.get();
         case POST:
            if (inputStream != null) {
               return request.post(Entity.entity(inputStream, contentType));
            }

            return request.method(httpMethod.getLabel());
         case PUT:
            if (inputStream != null) {
               return request.put(Entity.entity(inputStream, contentType));
            }

            return request.method(httpMethod.getLabel());
         case DELETE:
            return request.delete();
         case HEAD:
            return request.head();
         default:
            throw new RuntimeException("Unsupported HTTP method: " + httpMethod);
      }
   }

   protected void validateRequest(GatewayInfo gatewayInfo) throws PipelineException {
      PipelineInfo pipelineInfo = this.store.getInfo(gatewayInfo.getPipelineId());
      Utils.checkState(pipelineInfo != null, "Invalid Pipeline Id");
      PipelineState pipelineState = this.manager.getPipelineState(gatewayInfo.getPipelineId(), "0");
      Utils.checkState(pipelineState != null && pipelineState.getStatus().isActive(), "Pipeline is not active");
   }

   protected abstract String getBaseUrlPath();
}
