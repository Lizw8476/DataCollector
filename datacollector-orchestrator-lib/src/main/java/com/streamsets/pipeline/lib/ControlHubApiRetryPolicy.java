package com.streamsets.pipeline.lib;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.config.ControlHubConfig;
import com.streamsets.pipeline.lib.orchestrator.connection.AuthenticationType;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import javax.ws.rs.core.Response.Status.Family;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ControlHubApiRetryPolicy {
   private static final Logger LOG = LoggerFactory.getLogger(ControlHubApiRetryPolicy.class);
   private final ControlHubConfig controlHubConfig;
   private final Stage.Context context;
   private final RetryConfig retryConfig;
   public static final int MAX_UNAUTHORIZED_ERROR_RETRIES = 10;
   public static final long TIME_BETWEEN_UNAUTHORIZED_ERROR_RETRIES = 5000L;
   private int unauthorizedRetryCount;

   public ControlHubApiRetryPolicy(ControlHubConfig controlHubConfig, Stage.Context context) {
      this.context = context;
      this.controlHubConfig = controlHubConfig;
      this.retryConfig = this.buildRetryConfig(controlHubConfig);
   }

   public Object retry(Callable callable) throws Exception {
      this.unauthorizedRetryCount = 0;
      return RetryRegistry.of(this.retryConfig).retry(UUID.randomUUID().toString()).executeCallable(callable);
   }

   private RetryConfig buildRetryConfig(ControlHubConfig controlHubConfig) {
      return RetryConfig.custom().maxAttempts(controlHubConfig.numberOfRetries).waitDuration(Duration.of((long)controlHubConfig.retryInterval, ChronoUnit.MILLIS)).failAfterMaxAttempts(true).intervalBiFunction((numOfAttempts, either) -> {
         if (either.isRight()) {
            Response response = (Response)either.get();
            if (this.isTokenExpired(response)) {
               LOG.debug(String.format("Changing retry time to %d milliseconds.", 5000L));
               return 5000L;
            }
         }

         return (long)controlHubConfig.retryInterval;
      }).retryOnResult((response) -> {
         boolean shouldRetry = true;
         if (response != null) {
            if (this.isResponseValid((Response)response)) {
               shouldRetry = false;
            } else if (this.isTokenExpired((Response)response)) {
               shouldRetry = this.renewToken();
            }
         }

         return shouldRetry;
      }).retryOnException((throwable) -> {
         boolean shouldRetry = false;
         if (!(throwable instanceof ControlHubApiError) && !(throwable instanceof ControlHubApiException) && !(throwable instanceof ControlHubCoreException) && !(throwable instanceof ControlHubTimeoutError) && !(throwable instanceof ControlHubServerError)) {
            if (throwable instanceof ControlHubUnauthorizedError) {
               shouldRetry = this.renewToken();
            }
         } else {
            shouldRetry = true;
         }

         return shouldRetry;
      }).build();
   }

   private boolean isResponseValid(Response response) {
      return Family.familyOf(response.getStatus()) == Family.SUCCESSFUL;
   }

   private boolean isTokenExpired(Response response) {
      return Status.fromStatusCode(response.getStatus()) == Status.UNAUTHORIZED;
   }

   boolean renewToken() {
      boolean tokenRenewed = false;
      if (this.unauthorizedRetryCount < 10) {
         ++this.unauthorizedRetryCount;
         if (this.controlHubConfig.connection.authenticationType == AuthenticationType.USER_PASSWORD) {
            LOG.debug(ControlHubMessages.MESSAGE_02.getMessage(), this.unauthorizedRetryCount);
            List issues = new ArrayList();
            tokenRenewed = this.controlHubConfig.init(this.context, issues) && issues.isEmpty();
            if (tokenRenewed) {
               LOG.debug(ControlHubMessages.MESSAGE_03.getMessage());
            } else {
               LOG.error(ControlHubMessages.MESSAGE_04.getMessage());
               Iterator var3 = issues.iterator();

               while(var3.hasNext()) {
                  Stage.ConfigIssue issue = (Stage.ConfigIssue)var3.next();
                  LOG.error(ControlHubMessages.MESSAGE_05.getMessage(), issue.toString());
               }
            }
         }
      } else {
         LOG.error("Unable to renew token after {} retries", 10);
      }

      return tokenRenewed;
   }
}
