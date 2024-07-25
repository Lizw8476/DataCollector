package com.streamsets.pipeline.lib.datawarehouse.azure.accessor;

import com.azure.core.http.HttpPipelineCallContext;
import com.azure.core.http.HttpPipelineNextPolicy;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.util.Context;
import com.streamsets.pipeline.api.Target;
import reactor.core.publisher.Mono;

public abstract class AzureAccessor {
   protected final AzureCredentialConfigs credentialConfigs;
   protected final AzureConnectionConfigs connectionConfigs;
   protected final Target.Context context;
   protected static final String USER_AGENT_STRING = "APN/1.0 streamsets/1.0 datacollector/%s synapse/%s";

   AzureAccessor(AzureCredentialConfigs credentialConfigs, AzureConnectionConfigs connectionConfigs, Target.Context context) {
      this.credentialConfigs = credentialConfigs;
      this.connectionConfigs = connectionConfigs;
      this.context = context;
   }

   public abstract void getContainerProperties(String var1, String var2);

   public abstract void upload(String var1, String var2, byte[] var3, long var4, long var6);

   public abstract void delete(String var1, String var2);

   protected Context getUserAgentAppendContext() {
      return new Context("Append-User-Agent", "context suffix");
   }

   protected UserAgentAppendPolicy getUserAgentAppendPolicy() {
      return new UserAgentAppendPolicy(String.format("APN/1.0 streamsets/1.0 datacollector/%s synapse/%s", this.context.getEnvironmentVersion(), this.context.getStageInfo().getVersion()));
   }

   protected static class UserAgentAppendPolicy implements HttpPipelinePolicy {
      private final String userAgentSuffix;
      private static final String USER_AGENT = "User-Agent";

      public UserAgentAppendPolicy(String userAgentSuffix) {
         this.userAgentSuffix = userAgentSuffix;
      }

      public Mono process(HttpPipelineCallContext httpPipelineCallContext, HttpPipelineNextPolicy httpPipelineNextPolicy) {
         String agent = httpPipelineCallContext.getHttpRequest().getHeaders().get("User-Agent").getValue();
         httpPipelineCallContext.getHttpRequest().getHeaders().put("User-Agent", agent + this.userAgentSuffix);
         return httpPipelineNextPolicy.process();
      }
   }
}
