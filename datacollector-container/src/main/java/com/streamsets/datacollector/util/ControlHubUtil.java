package com.streamsets.datacollector.util;

import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.event.client.impl.MovedDpmJerseyClientFilter;
import com.streamsets.datacollector.execution.CommitPipelineJson;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import com.streamsets.lib.security.http.DpmClientInfo;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.filter.CsrfProtectionFilter;

public class ControlHubUtil {
   public static PipelineConfigurationJson publishPipeline(HttpServletRequest request, DpmClientInfo dpmClientInfo, CommitPipelineJson commitPipelineModel) throws IOException, PipelineException {
      SSOPrincipal ssoPrincipal = (SSOPrincipal)request.getUserPrincipal();
      String userAuthToken = ssoPrincipal.getTokenStr();
      ClientConfig clientConfig = new ClientConfig();
      clientConfig.register(new MovedDpmJerseyClientFilter(dpmClientInfo));
      Client client = ClientBuilder.newClient(clientConfig);
      Response response = client.target(dpmClientInfo.getDpmBaseUrl() + "pipelinestore/rest/v1/pipelines").request().header("X-SS-User-Auth-Token", userAuthToken).header("X-Requested-By", "SDC").put(Entity.json(commitPipelineModel));

      PipelineConfigurationJson var9;
      try {
         if (response.getStatus() != Status.CREATED.getStatusCode()) {
            throw new PipelineException(ContainerError.CONTAINER_01700, new Object[]{response.getStatus(), response.readEntity(String.class)});
         }

         Map responseData = (Map)response.readEntity(Map.class);
         var9 = (PipelineConfigurationJson)ObjectMapperFactory.get().readValue((String)responseData.get("pipelineDefinition"), PipelineConfigurationJson.class);
      } catch (Throwable var11) {
         if (response != null) {
            try {
               response.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }
         }

         throw var11;
      }

      if (response != null) {
         response.close();
      }

      return var9;
   }

   public static Response getPipelines(HttpServletRequest request, DpmClientInfo dpmClientInfo, int offset, int len, String executionModes) {
      return getProxyMethod(request, dpmClientInfo, "pipelinestore/rest/v1/pipelines", ImmutableMap.of("offset", offset, "len", len, "executionModes", executionModes));
   }

   public static Response getPipeline(HttpServletRequest request, DpmClientInfo dpmClientInfo, String pipelineCommitId) {
      return getProxyMethod(request, dpmClientInfo, "pipelinestore/rest/v1/pipelineCommit/" + pipelineCommitId, null);
   }

   public static Response getPipelineCommitHistory(HttpServletRequest request, DpmClientInfo dpmClientInfo, String pipelineId, int offset, int len, String order) {
      return getProxyMethod(request, dpmClientInfo, "pipelinestore/rest/v1/pipeline/" + pipelineId + "/log", ImmutableMap.of("offset", offset, "len", len, "order", order));
   }

   public static Response getRemoteRoles(HttpServletRequest request, DpmClientInfo dpmClientInfo) {
      return getProxyMethod(request, dpmClientInfo, "security/rest/v1/currentUser", null);
   }

   public static Response getControlHubUsers(HttpServletRequest request, DpmClientInfo dpmClientInfo, int offset, int len) {
      String orgId = getOrganizationId(request);
      return getProxyMethod(request, dpmClientInfo, "security/rest/v1/organization/" + orgId + "/users", ImmutableMap.of("offset", offset, "len", len));
   }

   public static Response getControlHubGroups(HttpServletRequest request, DpmClientInfo dpmClientInfo, int offset, int len) {
      String orgId = getOrganizationId(request);
      return getProxyMethod(request, dpmClientInfo, "security/rest/v1/organization/" + orgId + "/groups", ImmutableMap.of("offset", offset, "len", len));
   }

   private static Response getProxyMethod(HttpServletRequest request, DpmClientInfo dpmClientInfo, String resourceUrl, Map<String, Object> queryParams) {
      ClientConfig clientConfig = new ClientConfig();
      clientConfig.register(new MovedDpmJerseyClientFilter(dpmClientInfo));
      Client client = ClientBuilder.newClient(clientConfig);
      SSOPrincipal ssoPrincipal = (SSOPrincipal)request.getUserPrincipal();
      String userAuthToken = ssoPrincipal.getTokenStr();
      WebTarget webTarget = client.target(dpmClientInfo.getDpmBaseUrl() + resourceUrl);
      if (queryParams != null) {
         Objects.requireNonNull(webTarget);
         queryParams.forEach((x$0, xva$1) -> {
            webTarget.queryParam(x$0, new Object[]{xva$1});
         });
      }

      return webTarget.request().header("X-SS-User-Auth-Token", userAuthToken).header("X-Requested-By", "SDC").get();
   }

   private static String getOrganizationId(HttpServletRequest request) {
      SSOPrincipal ssoPrincipal = (SSOPrincipal)request.getUserPrincipal();
      return ssoPrincipal.getOrganizationId();
   }

   public static boolean canReadJob(RuntimeInfo runtimeInfo, HttpServletRequest request, String jobId) {
      DpmClientInfo dpmClientInfo = (DpmClientInfo)runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
      SSOPrincipal ssoPrincipal = (SSOPrincipal)request.getUserPrincipal();
      String userAuthToken = ssoPrincipal.getTokenStr();
      Response response = null;

      boolean var9;
      try {
         ClientConfig clientConfig = new ClientConfig();
         clientConfig.register(new MovedDpmJerseyClientFilter(dpmClientInfo));
         clientConfig.register(new CsrfProtectionFilter("CSRF"));
         Client client = ClientBuilder.newClient(clientConfig);
         response = client.target(Utils.format("{}jobrunner/rest/v1/job/{}/validateAccess", new Object[]{dpmClientInfo.getDpmBaseUrl(), jobId})).request().header("X-SS-User-Auth-Token", userAuthToken).header("X-Requested-By", true).get();
         var9 = response.getStatus() == Status.OK.getStatusCode();
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return var9;
   }
}
