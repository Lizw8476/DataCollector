package com.streamsets.pipeline.stage.webclient.service.adapter;

import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientExceptionMatcher;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientStatusMatcher;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent.TaskRetryAgent;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientPlan;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientTask;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskSpecification;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientProxyCredentials;
import java.net.Proxy;
import nl.altindag.ssl.SSLFactory;

public interface WebClientAdapter extends AutoCloseable {
   Builder builder();

   WebClientRealm realm();

   WebClientExceptionMatcher exceptionMatcher();

   WebClientStatusMatcher statusMatcher();

   WebClientPlan plan(WebClientRealm var1, WebClientPlanSpecification var2);

   WebClientTask task(WebClientRealm var1, WebClientTaskSpecification var2);

   TaskRetryAgent taskRetry(WebClientRealm var1);

   public interface Builder {
      Builder withCredentials(WebClientCredentials var1);

      Builder withSSL(SSLFactory var1);

      Builder withProxy(Proxy var1, WebClientProxyCredentials var2);

      WebClientAdapter build(WebClientRealm var1);
   }
}
