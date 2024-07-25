package com.streamsets.datacollector.creation;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.ConnectionConfiguration;
import com.streamsets.datacollector.event.client.impl.MovedDpmJerseyClientFilter;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.ConnectionConfigurationJson;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.http.DpmClientInfo;
import java.util.Iterator;
import java.util.Map;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status.Family;
import org.glassfish.jersey.client.ClientConfig;

public class ConnectionRetriever {
   private static final String CONNECTION_RETRIEVAL_PATH_PREFIX = "connection/rest/v1/connection/";
   private static final String CONNECTION_RETRIEVAL_PATH_POSTFIX = "/configs";
   private static final String USER_PARAM = "user";
   private final RuntimeInfo runtimeInfo;

   public ConnectionRetriever(Configuration configuration, RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
   }

   public ConnectionConfiguration get(String connectionId, ConfigInjector.Context context) {
      if (this.runtimeInfo.isDPMEnabled()) {
         ClassLoader current = Thread.currentThread().getContextClassLoader();
         Thread.currentThread().setContextClassLoader(this.getClass().getClassLoader());

         ConnectionConfiguration var8;
         try {
            WebTarget target = this.getClient().target(this.getDpmClientInfo().getDpmBaseUrl() + "connection/rest/v1/connection/" + connectionId + "/configs");
            target = target.queryParam("user", new Object[]{context.getUser()});
            Invocation.Builder builder = target.request();
            builder.header("X-Requested-By", "SDC");
            Iterator var6 = this.getDpmClientInfo().getHeaders().entrySet().iterator();

            while(var6.hasNext()) {
               Map.Entry entry = (Map.Entry)var6.next();
               builder.header((String)entry.getKey(), ((String)entry.getValue()).trim());
            }

            Response response = builder.get();
            if (response.getStatusInfo().getFamily() != Family.SUCCESSFUL) {
               String error = (String)response.readEntity(String.class);
               context.createIssue(CreationError.CREATION_1104, response.getStatusInfo().getStatusCode(), error);
               return null;
            }

            ConnectionConfigurationJson ccj = (ConnectionConfigurationJson)response.readEntity(ConnectionConfigurationJson.class);
            var8 = BeanHelper.unwrapConnectionConfiguration(ccj);
         } catch (Exception var12) {
            context.createIssue(CreationError.CREATION_1104, var12.getMessage(), var12);
            return null;
         } finally {
            Thread.currentThread().setContextClassLoader(current);
         }

         return var8;
      } else {
         context.createIssue(CreationError.CREATION_1105);
         return null;
      }
   }

   private DpmClientInfo getDpmClientInfo() {
      return (DpmClientInfo)this.runtimeInfo.getAttribute(DpmClientInfo.RUNTIME_INFO_ATTRIBUTE_KEY);
   }

   @VisibleForTesting
   ClientConfig getClientConfig() {
      ClientConfig clientConfig = new ClientConfig();
      clientConfig.register(new MovedDpmJerseyClientFilter(this.getDpmClientInfo()));
      return clientConfig;
   }

   @VisibleForTesting
   Client getClient() {
      return ClientBuilder.newClient(this.getClientConfig());
   }
}
