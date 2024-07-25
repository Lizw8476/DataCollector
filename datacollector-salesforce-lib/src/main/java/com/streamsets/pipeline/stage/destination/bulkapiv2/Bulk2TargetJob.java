package com.streamsets.pipeline.stage.destination.bulkapiv2;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty.Access;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sforce.soap.partner.PartnerConnection;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.ColumnDelimiter;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.ContentType;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Endpoint;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.HttpContentType;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobSelector;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobState;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobType;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.LineEnding;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Operation;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.RequestHeader;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.ResponseHeader;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.StreamResult;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion.InputStreamConsumer;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2Constants;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.commons.io.IOUtils;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.api.ContentResponse;
import org.eclipse.jetty.client.api.Request;
import org.eclipse.jetty.client.api.Response;
import org.eclipse.jetty.client.util.BytesContentProvider;
import org.eclipse.jetty.client.util.InputStreamResponseListener;
import org.eclipse.jetty.client.util.StringContentProvider;
import org.eclipse.jetty.http.HttpMethod;
import org.eclipse.jetty.http.HttpStatus;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@JsonInclude(Include.NON_EMPTY)
@JsonIgnoreProperties(
   ignoreUnknown = true
)
@JsonAutoDetect(
   fieldVisibility = Visibility.PUBLIC_ONLY,
   getterVisibility = Visibility.NONE,
   setterVisibility = Visibility.NONE
)
public class Bulk2TargetJob {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2TargetJob.class);
   private static final int AUTH_RETRIES = 2;
   public String id;
   public Operation operation;
   public String object;
   public String query;
   public String createdById;
   public String createdDate;
   public String systemModstamp;
   public JobState state;
   public String concurrencyMode;
   public ContentType contentType;
   @JsonProperty(
      access = Access.WRITE_ONLY
   )
   public Double apiVersion;
   public JobType jobType;
   public String contentUrl;
   public LineEnding lineEnding;
   public String columnDelimiter;
   public Integer numberRecordsProcessed;
   public Integer numberRecordsFailed;
   public Integer retries;
   public Integer totalProcessingTime;
   public Integer apiActiveProcessingTime;
   public Integer apexProcessingTime;
   public String errorMessage;
   public String externalIdFieldName;
   private final Map additionalProperties;
   private Integer timeout;
   private HttpClient httpClient;
   private String instanceUrl;
   private PartnerConnection connection;
   private final int maxQueryRetries;

   public Bulk2TargetJob() {
      this.columnDelimiter = ColumnDelimiter.CARET.toString();
      this.additionalProperties = new HashMap();
      this.maxQueryRetries = 5;
   }

   public Bulk2TargetJob(HttpClient httpClient, PartnerConnection connection, String apiVersion, Operation operation, Integer timeout) {
      this.columnDelimiter = ColumnDelimiter.CARET.toString();
      this.additionalProperties = new HashMap();
      this.maxQueryRetries = 5;
      String soapEndpoint = connection.getConfig().getServiceEndpoint();
      this.httpClient = httpClient;
      this.connection = connection;
      this.instanceUrl = soapEndpoint.substring(0, soapEndpoint.indexOf("/services/Soap/"));
      this.apiVersion = Double.valueOf(apiVersion);
      this.operation = operation;
      this.timeout = timeout;
   }

   public @NotNull Map getAdditionalProperties() {
      return this.additionalProperties;
   }

   public void setAdditionalProperty(String name, Object value) {
      this.additionalProperties.put(name, value);
   }

   private @NotNull ContentResponse doHttpRequest(Request request) throws InterruptedException {
      return doHttpRequest(request, this.connection, true);
   }

   private static @NotNull ContentResponse doHttpRequest(Request request, PartnerConnection connection) throws InterruptedException {
      return doHttpRequest(request, connection, true);
   }

   private static @NotNull ContentResponse doHttpRequest(Request request, PartnerConnection connection, boolean retry) throws InterruptedException {
      ContentResponse response = null;
      int i = 0;

      while(true) {
         if (i < 2) {
            try {
               response = request.send();
            } catch (ExecutionException | TimeoutException var7) {
               throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var7), ForceUtils.getExceptionMessage(var7), var7});
            }

            int statusCode = response.getStatus();
            String content = response.getContentAsString();
            if (!HttpStatus.isSuccess(statusCode)) {
               if (statusCode == 401 && i == 0) {
                  ForceUtils.renewSession(connection);
                  ++i;
                  continue;
               }

               throw new StageException(Errors.FORCE_60, new Object[]{statusCode, content});
            }
         }

         return response;
      }
   }

   private @NotNull StreamResult doHttpRequestStream(Request request) throws InterruptedException {
      return this.doHttpRequestStream(request, true);
   }

   private @NotNull StreamResult doHttpRequestStream(Request request, boolean retry) throws InterruptedException {
      StreamResult streamResult = null;
      int i = 0;

      while(true) {
         if (i < 2) {
            InputStreamResponseListener listener = new InputStreamResponseListener();
            Response response = null;
            int retries = 0;
            boolean responseReceived = false;
            Exception latestException = null;

            while(retries <= 5 && !responseReceived) {
               request.send(listener);

               try {
                  response = listener.get((long)this.timeout, TimeUnit.SECONDS);
                  responseReceived = true;
               } catch (Exception var13) {
                  LOG.info("The query for the job result failed. Retry {} out of {}", retries, 5);
                  Thread.sleep(1000L);
                  ++retries;
                  latestException = var13;
               }
            }

            if (!responseReceived) {
               throw new StageException(Errors.FORCE_63, new Object[]{5, latestException});
            }

            int statusCode = response.getStatus();
            if (!HttpStatus.isSuccess(statusCode)) {
               if (statusCode == 401 && i == 0) {
                  ForceUtils.renewSession(this.connection);
                  ++i;
                  continue;
               }

               try {
                  String error = IOUtils.toString(listener.getInputStream(), StandardCharsets.UTF_8);
                  throw new StageException(Errors.FORCE_60, new Object[]{statusCode, error});
               } catch (IOException var12) {
                  throw new StageException(Errors.FORCE_60, new Object[]{statusCode, "Caught exception reading HTTP response", var12});
               }
            }

            if (this.operation.isQuery()) {
               streamResult = new StreamResult(listener.getInputStream(), response.getHeaders().get(ResponseHeader.LOCATOR_RESPONSE_HEADER.asString()), Integer.parseInt(response.getHeaders().get(ResponseHeader.NUM_RECORDS_RESPONSE_HEADER.asString())));
            } else {
               streamResult = new StreamResult(listener.getInputStream());
            }
         }

         return streamResult;
      }
   }

   public static @NotNull Bulk2TargetJob createJob(Bulk2TargetJob inJob, JobSelector jobSelector) throws InterruptedException {
      inJob.contentType = ContentType.CSV;
      inJob.lineEnding = LineEnding.CRLF;
      ObjectMapper mapper = new ObjectMapper();

      String payload;
      try {
         payload = mapper.writeValueAsString(inJob);
      } catch (JsonProcessingException var10) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var10), ForceUtils.getExceptionMessage(var10), var10});
      }

      Request request = inJob.httpClient.newRequest(Endpoint.JOBS.asURI(inJob.instanceUrl, inJob.apiVersion, jobSelector.asString())).method(HttpMethod.POST).content(new StringContentProvider(payload), null).header(RequestHeader.AUTHORIZATION.asString(), makeAuthValue(inJob.connection.getSessionHeader().getSessionId())).header(RequestHeader.CONTENT_TYPE.asString(), HttpContentType.APPLICATION_JSON_CHARSET_UTF_8.asString()).header(RequestHeader.ACCEPT.asString(), HttpContentType.APPLICATION_JSON.asString());
      ContentResponse response = doHttpRequest(request, inJob.connection);
      String content = response.getContentAsString();

      Bulk2TargetJob outJob;
      try {
         outJob = (Bulk2TargetJob)mapper.readValue(content, Bulk2TargetJob.class);
      } catch (IOException var9) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var9), ForceUtils.getExceptionMessage(var9), var9});
      }

      outJob.init(inJob);
      LOG.debug("Created Bulk API {} job {}", outJob.operation, outJob.id);
      return outJob;
   }

   public static @NotNull Bulk2TargetJob createIngestJob(HttpClient httpClient, PartnerConnection connection, String apiVersion, String sobjectType, Operation operation, String externalIdField, Integer timeout) throws InterruptedException {
      Bulk2TargetJob job = new Bulk2TargetJob(httpClient, connection, apiVersion, operation, timeout);
      job.object = sobjectType;
      job.externalIdFieldName = externalIdField;
      return createJob(job, JobSelector.INGEST);
   }

   public static @NotNull Bulk2TargetJob createQueryJob(HttpClient httpClient, PartnerConnection connection, String apiVersion, String query, boolean queryAll, Integer timeout) throws InterruptedException {
      Bulk2TargetJob job = new Bulk2TargetJob(httpClient, connection, apiVersion, queryAll ? Operation.QUERY_ALL : Operation.QUERY, timeout);
      job.query = query;
      return createJob(job, JobSelector.QUERY);
   }

   public static @NotNull Bulk2TargetJob prepareJob(HttpClient httpClient, PartnerConnection connection, String apiVersion, String query, boolean queryAll, Integer timeout) throws InterruptedException {
      Bulk2TargetJob job = new Bulk2TargetJob(httpClient, connection, apiVersion, queryAll ? Operation.QUERY_ALL : Operation.QUERY, timeout);
      job.query = query;
      return job;
   }

   private @NotNull Request makeRequest(URI uri, String method, String accept) {
      return this.httpClient.newRequest(uri).method(method).header(RequestHeader.AUTHORIZATION.asString(), makeAuthValue(this.connection.getSessionHeader().getSessionId())).header(RequestHeader.ACCEPT.asString(), accept).idleTimeout(600L, TimeUnit.SECONDS).timeout(600L, TimeUnit.SECONDS);
   }

   private @NotNull Request makeRequest(URI uri, HttpMethod method, String accept) {
      return this.makeRequest(uri, method.toString(), accept);
   }

   public void createBatch(byte[] bytes) throws InterruptedException {
      Request request = this.makeRequest(Endpoint.INGEST_JOB_BATCHES.asURI(this.instanceUrl, this.apiVersion, this.id), HttpMethod.PUT, HttpContentType.APPLICATION_JSON.asString()).content(new BytesContentProvider(new byte[][]{bytes}), null).header(RequestHeader.CONTENT_TYPE.asString(), HttpContentType.TEXT_CSV.asString());
      this.doHttpRequest(request);
      LOG.debug("Wrote Bulk API batch");
   }

   private void setState(JobState state) throws InterruptedException {
      Request request = this.makeRequest(Endpoint.INGEST_JOB.asURI(this.instanceUrl, this.apiVersion, this.id), "PATCH", HttpContentType.APPLICATION_JSON.asString()).content(new StringContentProvider("{\"state\" : \"" + state + "\"}"), null).header(RequestHeader.CONTENT_TYPE.asString(), HttpContentType.APPLICATION_JSON_CHARSET_UTF_8.asString());
      ContentResponse response = this.doHttpRequest(request);
      String content = response.getContentAsString();
      ObjectMapper mapper = new ObjectMapper();

      Bulk2TargetJob job;
      try {
         job = (Bulk2TargetJob)mapper.readValue(content, Bulk2TargetJob.class);
      } catch (IOException var8) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var8), ForceUtils.getExceptionMessage(var8), var8});
      }

      if (job.state != state) {
         throw new StageException(Errors.FORCE_61, new Object[]{job.id, job.state});
      } else {
         job.init(this);
         LOG.debug("Created Bulk API job {}", job.id);
      }
   }

   private static String makeAuthValue(String token) {
      return "OAuth " + token;
   }

   public void close() throws InterruptedException {
      this.setState(JobState.UploadComplete);
   }

   public void abort() throws InterruptedException {
      this.setState(JobState.Aborted);
   }

   private void init(Bulk2TargetJob job) {
      this.httpClient = job.httpClient;
      this.connection = job.connection;
      this.instanceUrl = job.instanceUrl;
      this.timeout = job.timeout;
   }

   private Bulk2TargetJob getInformation(JobSelector jobSelector) throws InterruptedException {
      Request request = this.makeRequest(Endpoint.JOB.asURI(this.instanceUrl, this.apiVersion, jobSelector.asString(), this.id), HttpMethod.GET, HttpContentType.APPLICATION_JSON.asString());
      ContentResponse response = this.doHttpRequest(request);
      ObjectMapper mapper = new ObjectMapper();
      String content = response.getContentAsString();

      Bulk2TargetJob job;
      try {
         job = (Bulk2TargetJob)mapper.readValue(content, Bulk2TargetJob.class);
      } catch (IOException var8) {
         throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var8), ForceUtils.getExceptionMessage(var8), var8});
      }

      job.init(this);
      return job;
   }

   public Bulk2TargetJob awaitIngestCompletion() throws InterruptedException {
      long sleepTime = 0L;

      Bulk2TargetJob job;
      do {
         do {
            Thread.sleep(sleepTime);
            LOG.debug("Awaiting Bulk API results... {}", this.id);
            sleepTime = 1000L;
            job = this.getInformation(JobSelector.INGEST);
         } while(job.state == JobState.UploadComplete);
      } while(job.state == JobState.InProgress);

      return job;
   }

   public Bulk2TargetJob getQueryInformation() throws InterruptedException {
      return this.getInformation(JobSelector.QUERY);
   }

   public @NotNull StreamResult getQueryResult(String locator, int maxRecords) throws InterruptedException {
      Request request = this.makeRequest(Endpoint.QUERY_JOB_RESULTS.asURI(this.instanceUrl, this.apiVersion, this.id), HttpMethod.GET, HttpContentType.TEXT_CSV.asString());
      if (maxRecords > 0) {
         request.param("maxRecords", String.valueOf(maxRecords));
      }

      if (locator != null) {
         request.param("locator", locator);
      }

      return this.doHttpRequestStream(request);
   }

   public @NotNull InputStreamConsumer getFailedRecords() throws InterruptedException {
      InputStreamConsumer consumer = null;
      boolean ok = false;
      int retries = -1;

      while(!ok && (long)retries < 10L) {
         try {
            Request request = this.makeRequest(Endpoint.INGEST_JOB_FAILED_RESULTS.asURI(this.instanceUrl, this.apiVersion, this.id), HttpMethod.GET, HttpContentType.TEXT_CSV.asString());
            StreamResult result = this.doHttpRequestStream(request);
            consumer = new InputStreamConsumer(result.inputStream);
            ok = true;
         } catch (Exception var7) {
            ++retries;
            if ((long)retries >= 10L) {
               throw new StageException(Errors.FORCE_66, new Object[]{var7});
            }

            try {
               Thread.sleep(Bulk2Constants.REQUEST_RETRIES_WAIT);
            } catch (InterruptedException var6) {
               throw new StageException(Errors.FORCE_57, new Object[0]);
            }
         }
      }

      return consumer;
   }
}
