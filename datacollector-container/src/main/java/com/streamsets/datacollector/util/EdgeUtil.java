package com.streamsets.datacollector.util;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import com.streamsets.datacollector.restapi.bean.PipelineInfoJson;
import com.streamsets.datacollector.restapi.bean.PipelineStateJson;
import com.streamsets.pipeline.api.ExecutionMode;
import java.net.ConnectException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.lang3.StringUtils;

public class EdgeUtil {
   public static final String EDGE_HTTP_URL = "edgeHttpUrl";

   public static void publishEdgePipeline(PipelineConfiguration pipelineConfiguration, String edgeHttpUrl) throws PipelineException {
      String pipelineId = pipelineConfiguration.getPipelineId();
      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), null, null, null);
      if (!pipelineConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
         throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{pipelineConfigBean.executionMode});
      } else {
         if (StringUtils.isEmpty(edgeHttpUrl)) {
            edgeHttpUrl = pipelineConfigBean.edgeHttpUrl;
         }

         Response response = null;

         try {
            response = ClientBuilder.newClient().target(edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId).request().get();
            UUID uuid;
            PipelineConfigurationJson pipelineConfigurationJson;
            if (response.getStatus() == Status.OK.getStatusCode()) {
               pipelineConfigurationJson = (PipelineConfigurationJson)response.readEntity(PipelineConfigurationJson.class);
               uuid = pipelineConfigurationJson.getUuid();
            } else {
               response.close();
               response = ClientBuilder.newClient().target(edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId).queryParam("description", new Object[]{pipelineConfiguration.getDescription()}).request().put(Entity.json(BeanHelper.wrapPipelineConfiguration(pipelineConfiguration)));
               pipelineConfigurationJson = (PipelineConfigurationJson)response.readEntity(PipelineConfigurationJson.class);
               uuid = pipelineConfigurationJson.getUuid();
            }

            response.close();
            pipelineConfiguration.setUuid(uuid);
            response = ClientBuilder.newClient().target(edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId).queryParam("pipelineTitle", new Object[]{pipelineConfiguration.getPipelineId()}).queryParam("description", new Object[]{pipelineConfiguration.getDescription()}).request().post(Entity.json(BeanHelper.wrapPipelineConfiguration(pipelineConfiguration)));
            if (response.getStatus() != Status.OK.getStatusCode()) {
               throw new PipelineException(ContainerError.CONTAINER_01605, new Object[]{response.getStatus(), response.readEntity(String.class)});
            }
         } catch (ProcessingException var10) {
            if (var10.getCause() instanceof ConnectException) {
               throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{edgeHttpUrl, var10});
            }

            throw var10;
         } finally {
            if (response != null) {
               response.close();
            }

         }

      }
   }

   public static PipelineStateJson getEdgePipelineState(PipelineConfiguration pipelineConfiguration) throws PipelineException {
      String pipelineId = pipelineConfiguration.getPipelineId();
      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), null, null, null);
      if (!pipelineConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
         throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{pipelineConfigBean.executionMode});
      } else {
         Response response = null;

         PipelineStateJson var4;
         try {
            response = ClientBuilder.newClient().target(pipelineConfigBean.edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId + "/status").request().get();
            if (response.getStatus() == Status.OK.getStatusCode()) {
               var4 = (PipelineStateJson)response.readEntity(PipelineStateJson.class);
               return var4;
            }

            var4 = null;
         } catch (ProcessingException var8) {
            if (var8.getCause() instanceof ConnectException) {
               throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{pipelineConfigBean.edgeHttpUrl, var8});
            }

            throw var8;
         } finally {
            if (response != null) {
               response.close();
            }

         }

         return var4;
      }
   }

   public static PipelineStateJson startEdgePipeline(PipelineConfiguration pipelineConfiguration, Map runtimeParameters) throws PipelineException {
      String pipelineId = pipelineConfiguration.getPipelineId();
      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), runtimeParameters, null, null);
      if (!pipelineConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
         throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{pipelineConfigBean.executionMode});
      } else {
         Response response = null;

         PipelineStateJson var5;
         try {
            response = ClientBuilder.newClient().target(pipelineConfigBean.edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId + "/start").request().post(Entity.json(runtimeParameters));
            if (response.getStatus() != Status.OK.getStatusCode()) {
               throw new PipelineException(ContainerError.CONTAINER_01603, new Object[]{response.getStatus(), response.readEntity(String.class)});
            }

            var5 = (PipelineStateJson)response.readEntity(PipelineStateJson.class);
         } catch (ProcessingException var9) {
            if (var9.getCause() instanceof ConnectException) {
               throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{pipelineConfigBean.edgeHttpUrl, var9});
            }

            throw var9;
         } finally {
            if (response != null) {
               response.close();
            }

         }

         return var5;
      }
   }

   public static PipelineStateJson stopEdgePipeline(PipelineConfiguration pipelineConfiguration, Map runtimeParameters) throws PipelineException {
      String pipelineId = pipelineConfiguration.getPipelineId();
      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), runtimeParameters, null, null);
      if (!pipelineConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
         throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{pipelineConfigBean.executionMode});
      } else {
         Response response = null;

         PipelineStateJson var5;
         try {
            response = ClientBuilder.newClient().target(pipelineConfigBean.edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId + "/stop").request().post(Entity.json(runtimeParameters));
            if (response.getStatus() != Status.OK.getStatusCode()) {
               throw new PipelineException(ContainerError.CONTAINER_01603, new Object[]{response.getStatus(), response.readEntity(String.class)});
            }

            var5 = (PipelineStateJson)response.readEntity(PipelineStateJson.class);
         } catch (ProcessingException var9) {
            if (var9.getCause() instanceof ConnectException) {
               throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{pipelineConfigBean.edgeHttpUrl, var9});
            }

            throw var9;
         } finally {
            if (response != null) {
               response.close();
            }

         }

         return var5;
      }
   }

   public static MetricRegistryJson getEdgePipelineMetrics(PipelineConfiguration pipelineConfiguration) throws PipelineException {
      String pipelineId = pipelineConfiguration.getPipelineId();
      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), null, null, null);
      if (!pipelineConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
         throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{pipelineConfigBean.executionMode});
      } else {
         Response response = null;

         MetricRegistryJson var4;
         try {
            response = ClientBuilder.newClient().target(pipelineConfigBean.edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId + "/metrics").request().get();
            if (response.getStatus() == Status.OK.getStatusCode()) {
               var4 = (MetricRegistryJson)response.readEntity(MetricRegistryJson.class);
               return var4;
            }

            var4 = null;
         } catch (ProcessingException var8) {
            if (var8.getCause() instanceof ConnectException) {
               throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{pipelineConfigBean.edgeHttpUrl, var8});
            }

            throw var8;
         } finally {
            if (response != null) {
               response.close();
            }

         }

         return var4;
      }
   }

   public static void resetOffset(PipelineConfiguration pipelineConfiguration) throws PipelineException {
      String pipelineId = pipelineConfiguration.getPipelineId();
      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList(), null, null, null);
      if (!pipelineConfigBean.executionMode.equals(ExecutionMode.EDGE)) {
         throw new PipelineException(ContainerError.CONTAINER_01600, new Object[]{pipelineConfigBean.executionMode});
      } else {
         Response response = null;

         try {
            response = ClientBuilder.newClient().target(pipelineConfigBean.edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId + "/resetOffset").request().post(null);
            if (response.getStatus() != Status.OK.getStatusCode()) {
               throw new PipelineException(ContainerError.CONTAINER_01604, new Object[]{response.getStatus(), response.readEntity(String.class)});
            }
         } catch (ProcessingException var8) {
            if (var8.getCause() instanceof ConnectException) {
               throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{pipelineConfigBean.edgeHttpUrl, var8});
            }

            throw var8;
         } finally {
            if (response != null) {
               response.close();
            }

         }

      }
   }

   public static List getEdgePipelines(String edgeHttpUrl) throws PipelineException {
      Response response = null;

      List var2;
      try {
         response = ClientBuilder.newClient().target(edgeHttpUrl + "/rest/v1/pipelines").request().get();
         if (response.getStatus() == Status.OK.getStatusCode()) {
            var2 = Arrays.asList((PipelineInfoJson[])response.readEntity(PipelineInfoJson[].class));
            return var2;
         }

         var2 = Collections.emptyList();
      } catch (ProcessingException var6) {
         if (var6.getCause() instanceof ConnectException) {
            throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{edgeHttpUrl, var6});
         }

         throw var6;
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return var2;
   }

   public static PipelineConfigurationJson getEdgePipeline(String edgeHttpUrl, String pipelineId) throws PipelineException {
      Response response = null;

      PipelineConfigurationJson var3;
      try {
         response = ClientBuilder.newClient().target(edgeHttpUrl + "/rest/v1/pipeline/" + pipelineId).request().get();
         if (response.getStatus() == Status.OK.getStatusCode()) {
            var3 = (PipelineConfigurationJson)response.readEntity(PipelineConfigurationJson.class);
            return var3;
         }

         var3 = null;
      } catch (ProcessingException var7) {
         if (var7.getCause() instanceof ConnectException) {
            throw new PipelineException(ContainerError.CONTAINER_01602, new Object[]{edgeHttpUrl, var7});
         }

         throw var7;
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return var3;
   }

   public static Response proxyRequestGET(String resourceUrl, String resource, Map params) {
      return proxyRequest("GET", resourceUrl, resource, params, null);
   }

   public static Response proxyRequestPOST(String resourceUrl, String resource, Map params, Object payload) {
      return proxyRequest("POST", resourceUrl, resource, params, payload);
   }

   public static Response proxyRequestDELETE(String resourceUrl, String resource, Map params) {
      return proxyRequest("DELETE", resourceUrl, resource, params, null);
   }

   private static Response proxyRequest(String method, String resourceUrl, String resource, Map params, Object payload) {
      WebTarget target = ClientBuilder.newClient().target(resourceUrl).path(resource);

      Map.Entry entry;
      for(Iterator var6 = params.entrySet().iterator(); var6.hasNext(); target = target.queryParam((String)entry.getKey(), new Object[]{entry.getValue()})) {
         entry = (Map.Entry)var6.next();
      }

      if ("GET".equals(method)) {
         return target.request().get();
      } else if ("POST".equals(method)) {
         return payload != null ? target.request().post(Entity.entity(payload, "application/json")) : target.request().method("POST");
      } else if ("DELETE".equals(method)) {
         return target.request().delete();
      } else {
         throw new RuntimeException("Unsupported HTTP method for proxying: " + method);
      }
   }
}
