package com.streamsets.datacollector.callback;

import com.streamsets.datacollector.event.dto.DisconnectedSsoCredentialsEvent;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.util.DisconnectedSecurityUtils;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.util.Map;
import javax.net.ssl.SSLContext;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.core.Response;
import org.glassfish.jersey.client.filter.CsrfProtectionFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class CallbackServerEventListener {
   private static final Logger LOG = LoggerFactory.getLogger(CallbackServerMetricsEventListener.class);
   private static final boolean IS_TRACE_ENABLED;
   private final String name;
   private final String rev;
   private final String user;
   private final RuntimeInfo runtimeInfo;
   private final String callbackServerURL;
   private final String sdcClusterToken;
   private final String sdcSlaveToken;
   private final Invocation.Builder request;

   CallbackServerEventListener(String user, String name, String rev, RuntimeInfo runtimeInfo, String callbackServerURL, String sdcClusterToken, String sdcSlaveToken) {
      this.name = name;
      this.rev = rev;
      this.user = user;
      this.runtimeInfo = runtimeInfo;
      this.callbackServerURL = callbackServerURL;
      Utils.checkNotNull(sdcClusterToken, "SDC Cluster Token");
      this.sdcClusterToken = sdcClusterToken;
      Utils.checkNotNull(sdcSlaveToken, "SDC Slave Token");
      this.sdcSlaveToken = sdcSlaveToken;
      SSLContext sslContext = runtimeInfo.getSSLContext();
      Client client;
      if (sslContext == null) {
         client = ClientBuilder.newClient();
      } else {
         client = ClientBuilder.newBuilder().sslContext(sslContext).build();
      }

      this.request = ((Client)client.register(new CsrfProtectionFilter("CSRF"))).target(callbackServerURL).request();
   }

   protected void callback(CallbackObjectType callbackObjectType, String callbackObject) {
      try {
         Map authenticationToken = this.runtimeInfo.getAuthenticationTokens();
         CallbackInfo callbackInfo = new CallbackInfo(this.user, this.name, this.rev, this.sdcClusterToken, this.sdcSlaveToken, this.runtimeInfo.getBaseHttpUrl(true), (String)authenticationToken.get("admin"), (String)authenticationToken.get("creator"), (String)authenticationToken.get("manager"), (String)authenticationToken.get("guest"), callbackObjectType, callbackObject, this.runtimeInfo.getId());
         if (IS_TRACE_ENABLED) {
            LOG.trace("Calling back on " + this.callbackServerURL + " with the sdc url of " + this.runtimeInfo.getBaseHttpUrl(true));
         }

         Response response = this.request.post(Entity.json(BeanHelper.wrapCallbackInfo(callbackInfo)));
         if (response.getStatus() != 200) {
            throw new RuntimeException("Failed : HTTP error code : " + response.getStatus());
         }

         if (this.runtimeInfo.isDPMEnabled()) {
            DisconnectedSsoCredentialsEvent disconnectedSsoCredentialsEvent = (DisconnectedSsoCredentialsEvent)response.readEntity(DisconnectedSsoCredentialsEvent.class);
            DisconnectedSecurityUtils.writeDisconnectedCredentials(new DataStore(new File(this.runtimeInfo.getDataDir(), "disconnected-sso-credentials.json")), disconnectedSsoCredentialsEvent);
         }
      } catch (Throwable var7) {
         LOG.warn("Error while calling callback to Callback Server , {}", var7.toString(), var7);
      }

   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
   }
}
