package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.Bulk2InputConfigBean;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2Constants;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2Environment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobRequest;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobResponse;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.RequestRetryControl;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.RequestRetryPolicy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.eclipse.jetty.client.api.ContentResponse;
import org.eclipse.jetty.client.api.Request;
import org.eclipse.jetty.client.api.Response;
import org.eclipse.jetty.client.util.InputStreamResponseListener;
import org.eclipse.jetty.client.util.StringContentProvider;
import org.eclipse.jetty.http.HttpMethod;
import org.eclipse.jetty.http.HttpStatus;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Job {
   private static final Logger LOG = LoggerFactory.getLogger(Job.class);
   private final Bulk2InputConfigBean configuration;
   private final Bulk2Environment environment;
   private final JobRequest request;

   public Job(Bulk2InputConfigBean configuration, Bulk2Environment environment, JobRequest request) {
      this.configuration = configuration;
      this.environment = environment;
      this.request = request;
   }

   public @NotNull JobResponse yield() throws InterruptedException {
      LOG.debug("Yield Job Request: {} ", this.request.toString());
      JobResponse response = null;
      String payload = null;
      String content = null;
      ObjectMapper mapper = new ObjectMapper();

      try {
         payload = mapper.writeValueAsString(this.request);
      } catch (JsonProcessingException var12) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var12), ForceUtils.getExceptionMessage(var12), var12});
      }

      RequestRetryPolicy policy = Bulk2Constants.RETRY_POLICY;
      RequestRetryControl control = new RequestRetryControl();

      do {
         try {
            Request restRequest = this.environment.getHttpClient().newRequest(Endpoint.JOBS.asURI(this.request.getEndpoint(), this.request.getApiVersion(), this.request.getJobSelector().asString())).method(HttpMethod.POST).content(new StringContentProvider(payload), null).header(RequestHeader.AUTHORIZATION.asString(), this.oauthToken()).header(RequestHeader.CONTENT_TYPE.asString(), HttpContentType.APPLICATION_JSON_CHARSET_UTF_8.asString()).header(RequestHeader.ACCEPT.asString(), HttpContentType.APPLICATION_JSON.asString());
            ContentResponse restResponse = restRequest.send();
            int statusCode = restResponse.getStatus();
            if (HttpStatus.isSuccess(statusCode)) {
               content = restResponse.getContentAsString();
               response = (JobResponse)mapper.readValue(content, JobResponse.class);
               LOG.debug("Yield Job Request: {} finished with response: {}", this.request, response.toString());
               return response;
            }

            control.status = HttpStatus.getCode(statusCode);
            control.exception = null;
            if (statusCode == 401) {
               ForceUtils.renewSession(this.environment.getPartnerConnection());
            }
         } catch (Exception var11) {
            control.status = null;
            control.exception = var11;
         }

         LOG.warn("Yield Job Request: {} failed. Waiting {} milliseconds to retry...", this.request, policy.getWait());

         try {
            Thread.sleep(policy.getWait());
         } catch (InterruptedException var10) {
            throw new StageException(Errors.FORCE_56, new Object[0]);
         }
      } while(!policy.reached(control));

      if (control.exception != null) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(control.exception), ForceUtils.getExceptionMessage(control.exception), control.exception});
      } else {
         throw new StageException(Errors.FORCE_59, new Object[]{control.status, control.status});
      }
   }

   public JobResponse check() throws InterruptedException {
      LOG.debug("Check Job Request: {} ", this.request.toString());
      JobResponse response = null;
      String content = null;
      ObjectMapper mapper = new ObjectMapper();
      RequestRetryPolicy policy = Bulk2Constants.RETRY_POLICY;
      RequestRetryControl control = new RequestRetryControl();

      do {
         try {
            Request restRequest = this.environment.getHttpClient().newRequest(Endpoint.JOB.asURI(this.request.getEndpoint(), this.request.getApiVersion(), this.request.getJobSelector().asString(), this.request.getJobId())).method(HttpMethod.GET).header(RequestHeader.AUTHORIZATION.asString(), this.oauthToken()).header(RequestHeader.ACCEPT.asString(), HttpContentType.APPLICATION_JSON.asString());
            ContentResponse restResponse = restRequest.send();
            int statusCode = restResponse.getStatus();
            if (HttpStatus.isSuccess(statusCode)) {
               content = restResponse.getContentAsString();
               response = (JobResponse)mapper.readValue(content, JobResponse.class);
               LOG.debug("Check Job Request: {} finished with response: {}", this.request, response.toString());
               return response;
            }

            control.status = HttpStatus.getCode(statusCode);
            control.exception = null;
            if (statusCode == 401) {
               ForceUtils.renewSession(this.environment.getPartnerConnection());
            }
         } catch (Exception var10) {
            control.status = null;
            control.exception = var10;
         }

         LOG.warn("Check Job Request: {} failed. Waiting {} milliseconds to retry...", this.request, policy.getWait());

         try {
            Thread.sleep(policy.getWait());
         } catch (InterruptedException var9) {
            throw new StageException(Errors.FORCE_56, new Object[0]);
         }
      } while(!policy.reached(control));

      if (control.exception != null) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(control.exception), ForceUtils.getExceptionMessage(control.exception), control.exception});
      } else {
         throw new StageException(Errors.FORCE_59, new Object[]{control.status, control.status});
      }
   }

   public JobResponse fetch() throws InterruptedException {
      LOG.debug("Fetch Job Request: {} ", this.request.toString());
      JobResponse response = null;
      RequestRetryPolicy policy = Bulk2Constants.RETRY_POLICY;
      RequestRetryControl control = new RequestRetryControl();

      do {
         try {
            Request restRequest = this.environment.getHttpClient().newRequest(Endpoint.QUERY_JOB_RESULTS.asURI(this.request.getEndpoint(), this.request.getApiVersion(), this.request.getJobId())).method(HttpMethod.GET).idleTimeout((long)this.configuration.queryTimeout, TimeUnit.SECONDS).timeout((long)this.configuration.queryTimeout, TimeUnit.SECONDS).header(RequestHeader.AUTHORIZATION.asString(), this.oauthToken()).header(RequestHeader.ACCEPT.asString(), HttpContentType.TEXT_CSV.asString()).header(RequestHeader.ACCEPT_ENCODING.asString(), HttpAcceptEncoding.GZIP.asString());
            if (this.request.getMaxRecords() > 0) {
               restRequest.param("maxRecords", String.valueOf(this.request.getMaxRecords()));
            }

            if (this.request.getLocator() != null) {
               restRequest.param("locator", this.request.getLocator());
            }

            InputStreamResponseListener inputStreamResponseListener = new InputStreamResponseListener();
            restRequest.send(inputStreamResponseListener);
            Response restResponse = inputStreamResponseListener.get((long)this.configuration.queryTimeout, TimeUnit.SECONDS);
            int statusCode = restResponse.getStatus();
            if (HttpStatus.isSuccess(statusCode)) {
               response = (new JobResponse()).setInputStream(inputStreamResponseListener.getInputStream()).setLocator(restResponse.getHeaders().get(ResponseHeader.LOCATOR_RESPONSE_HEADER.asString())).setNumberOfRecords(NumberUtils.toInt(restResponse.getHeaders().get(ResponseHeader.NUM_RECORDS_RESPONSE_HEADER.asString()), 0));
               LOG.debug("Fetch Job Request: {} finished with response: {}", this.request, response.toString());
               return response;
            }

            control.status = HttpStatus.getCode(statusCode);

            try {
               control.error = IOUtils.toString(inputStreamResponseListener.getInputStream(), StandardCharsets.UTF_8);
            } catch (IOException var10) {
               control.error = null;
            }

            control.exception = null;
            if (statusCode == 401) {
               ForceUtils.renewSession(this.environment.getPartnerConnection());
            }
         } catch (Exception var11) {
            control.status = null;
            control.error = null;
            control.exception = var11;
         }

         String message;
         if (control.exception == null) {
            message = "<none>";
         } else {
            message = control.exception.getClass().getSimpleName() + (control.exception.getMessage() == null ? "" : " - " + control.exception.getMessage());
         }

         LOG.warn("Fetch Job Request: {} failed with reason: {} & status: {} & error {}. Waiting {} milliseconds to retry...", new Object[]{this.request, message, control.status == null ? "<none>" : control.status, control.error == null ? "<none>" : control.error, policy.getWait()});

         try {
            Thread.sleep(policy.getWait());
         } catch (InterruptedException var9) {
            throw new StageException(Errors.FORCE_56, new Object[0]);
         }
      } while(!policy.reached(control));

      if (control.exception != null) {
         throw new StageException(Errors.FORCE_60, new Object[]{ForceUtils.getExceptionCode(control.exception), ForceUtils.getExceptionMessage(control.exception), null, control.exception});
      } else {
         throw new StageException(Errors.FORCE_60, new Object[]{control.status, control.status, control.error});
      }
   }

   private String oauthToken() {
      return "OAuth " + this.environment.getPartnerConnection().getSessionHeader().getSessionId();
   }
}
