package com.streamsets.pipeline.stage.destination.http;

import com.google.common.collect.Lists;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.Groups;
import com.streamsets.pipeline.lib.http.HttpClientCommon;
import com.streamsets.pipeline.lib.http.HttpErrorLabels;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.lib.ResponseType;
import com.streamsets.pipeline.stage.origin.http.PaginationMode;
import com.streamsets.pipeline.stage.util.http.HttpMetrics;
import com.streamsets.pipeline.stage.util.http.HttpMetricsLabels;
import com.streamsets.pipeline.stage.util.http.HttpStageLabel;
import com.streamsets.pipeline.stage.util.http.HttpStageUtil;
import com.streamsets.pipeline.stage.util.http.TimeoutType;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.client.AsyncInvoker;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.StreamingOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpClientTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(HttpClientTarget.class);
   private static final String REQUEST_STATUS_CONFIG_NAME = "HTTP-Status";
   private static final String SECURE_HEADERS_CONFIG_NAME = "secureHeaders";
   private final HttpClientTargetConfig conf;
   private final HttpClientCommon httpClientCommon;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private RateLimiter rateLimiter;
   private HttpMetrics httpMetrics;
   private int consecutiveTokenRenewals = 0;
   private ExecutorService batchRequestExecutor;

   protected HttpClientTarget(HttpClientTargetConfig conf) {
      this.conf = conf;
      this.httpClientCommon = new HttpClientCommon(conf.client);
      this.httpMetrics = new HttpMetrics(HttpStageLabel.DESTINATION, null);
   }

   protected List init() {
      List issues = super.init();
      int rateLimit = this.conf.rateLimit > 0 ? this.conf.rateLimit : Integer.MAX_VALUE;
      this.rateLimiter = RateLimiter.create((double)rateLimit);
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.httpClientCommon.init(issues, this.getContext());
      issues.addAll(HttpStageUtil.loadSecureProperties(this.getContext(), this.conf.secureHeaders, "secureHeaders"));
      if (issues.size() == 0) {
         this.conf.dataGeneratorFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.HTTP.name(), "conf.dataFormatConfig.", issues);
         this.generatorFactory = this.conf.dataGeneratorFormatConfig.getDataGeneratorFactory();
         this.httpMetrics.init(this.getContext());
      }

      this.batchRequestExecutor = Executors.newSingleThreadExecutor();
      return issues;
   }

   protected long timeNow() {
      return System.currentTimeMillis();
   }

   public void write(Batch batch) {
      long startTime = this.timeNow();
      if (this.conf.singleRequestPerBatch) {
         this.writeOneRequestPerBatch(batch);
      } else {
         this.writeOneRequestPerRecord(batch);
      }

      this.httpMetrics.updateTimers(HttpMetricsLabels.RECORD_TIMER, this.timeNow() - startTime);
   }

   private void writeOneRequestPerBatch(Batch batch) throws StageException {
      Response response = null;

      try {
         String contentType;
         try {
            if (batch.getRecords().hasNext()) {
               Record firstRecord = (Record)batch.getRecords().next();
               MultivaluedMap resolvedHeaders = this.httpClientCommon.resolveHeaders(this.conf.headers, this.conf.secureHeaders, firstRecord);
               Invocation.Builder builder = this.getBuilder(firstRecord).headers(resolvedHeaders);
               contentType = HttpStageUtil.getContentTypeWithDefault(resolvedHeaders, this.getContentType());
               HttpMethod method = this.httpClientCommon.getHttpMethod(this.conf.httpMethod, this.conf.methodExpression, firstRecord);
               long startTime = this.timeNow();
               if (method != HttpMethod.POST && method != HttpMethod.PUT && method != HttpMethod.PATCH && method != HttpMethod.DELETE) {
                  response = this.callWithMaxResponseTime(() -> {
                     return builder.method(method.getLabel());
                  });
               } else {
                  StreamingOutput streamingOutput = (outputStream) -> {
                     try {
                        DataGenerator dataGenerator = this.generatorFactory.getGenerator(outputStream);

                        try {
                           Iterator records = batch.getRecords();

                           while(true) {
                              if (!records.hasNext()) {
                                 dataGenerator.flush();
                                 break;
                              }

                              Record record = (Record)records.next();
                              dataGenerator.write(record);
                           }
                        } catch (Throwable var7) {
                           if (dataGenerator != null) {
                              try {
                                 dataGenerator.close();
                              } catch (Throwable var6) {
                                 var7.addSuppressed(var6);
                              }
                           }

                           throw var7;
                        }

                        if (dataGenerator != null) {
                           dataGenerator.close();
                        }

                     } catch (DataGeneratorException var8) {
                        throw new IOException(var8);
                     }
                  };
                  String finalContentType = contentType;
                  response = this.callWithMaxResponseTime(() -> {
                     return builder.method(method.getLabel(), Entity.entity(streamingOutput, finalContentType));
                  });
               }

               long endTimePetition = this.timeNow();
               this.httpMetrics.updateTimers(HttpMetricsLabels.REQUEST_TIMER, endTimePetition - startTime);
               String responseBody = "";
               if (response.hasEntity()) {
                  responseBody = (String)response.readEntity(String.class);
               }

               this.httpMetrics.updateGauge(HttpMetricsLabels.STATUS_COUNTER, Integer.toString(response.getStatus()));
               if (this.conf.client.useOAuth2 && (response.getStatus() == 403 || response.getStatus() == 401)) {
                  this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.TOKEN.getLabel());
                  ++this.consecutiveTokenRenewals;
                  HttpStageUtil.assertConsecutiveOAuth2TokenRenewalLimit(this.consecutiveTokenRenewals);
                  HttpStageUtil.getNewOAuth2Token(this.conf.client.oauth2, this.httpClientCommon.getClient());
                  this.writeOneRequestPerBatch(batch);
               } else if (response.getStatus() >= 200 && response.getStatus() < 300) {
                  long endTimeRequest = this.timeNow();
                  this.httpMetrics.updateTimers(HttpMetricsLabels.SUCCESSFUL_REQUEST_TIMER, endTimeRequest - startTime);
                  this.consecutiveTokenRenewals = 0;
                  if (this.conf.responseConf.sendResponseToOrigin) {
                     if (ResponseType.SUCCESS_RECORDS.equals(this.conf.responseConf.responseType)) {
                        Iterator records = batch.getRecords();

                        while(records.hasNext()) {
                           ((Target.Context)this.getContext()).toSourceResponse((Record)records.next());
                        }
                     } else {
                        ((Target.Context)this.getContext()).toSourceResponse(this.createResponseRecord(responseBody, response.getStatus()));
                     }
                  }
               } else {
                  this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.STATUS.getLabel());
                  this.consecutiveTokenRenewals = 0;
                  this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new OnRecordErrorException(Errors.HTTP_40, new Object[]{response.getStatus(), response.getStatusInfo().getReasonPhrase() + " " + responseBody}));
               }
            }
         } catch (ProcessingException | IllegalStateException | TimeoutException | StageException var19) {
            TimeoutType timeoutType = HttpStageUtil.findTimeoutType(var19);
            Errors error = Errors.HTTP_41;
            if (timeoutType != TimeoutType.NONE) {
               error = Errors.HTTP_42;
               contentType = timeoutType == TimeoutType.UNKNOWN ? error.getMessage() : timeoutType.getMessage();
               LOG.error(contentType, var19);
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, timeoutType.getMetricsMessage());
            } else {
               LOG.error(error.getMessage(), var19.toString(), var19);
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.UNSPECIFIC.getLabel());
            }

            this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new OnRecordErrorException(error, new Object[]{var19}));
         }
      } finally {
         if (response != null) {
            response.close();
         }

      }

   }

   private void writeOneRequestPerRecord(Batch batch) throws StageException {
      List responses = new ArrayList();
      Iterator records = batch.getRecords();
      long start = this.timeNow();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         MultivaluedMap resolvedHeaders = this.httpClientCommon.resolveHeaders(this.conf.headers, this.conf.secureHeaders, record);
         AsyncInvoker asyncInvoker = this.getBuilder(record).headers(resolvedHeaders).async();
         String contentType = HttpStageUtil.getContentTypeWithDefault(resolvedHeaders, this.getContentType());
         HttpMethod method = this.httpClientCommon.getHttpMethod(this.conf.httpMethod, this.conf.methodExpression, record);
         this.rateLimiter.acquire();

         try {
            if (method != HttpMethod.POST && method != HttpMethod.PUT && method != HttpMethod.PATCH) {
               responses.add(asyncInvoker.method(method.getLabel()));
            } else {
               StreamingOutput streamingOutput = (outputStream) -> {
                  try {
                     DataGenerator dataGenerator = this.generatorFactory.getGenerator(outputStream);

                     try {
                        dataGenerator.write(record);
                        dataGenerator.flush();
                     } catch (Throwable var7) {
                        if (dataGenerator != null) {
                           try {
                              dataGenerator.close();
                           } catch (Throwable var6) {
                              var7.addSuppressed(var6);
                           }
                        }

                        throw var7;
                     }

                     if (dataGenerator != null) {
                        dataGenerator.close();
                     }

                  } catch (DataGeneratorException var8) {
                     throw new IOException(var8);
                  }
               };
               responses.add(asyncInvoker.method(method.getLabel(), Entity.entity(streamingOutput, contentType)));
            }

            long endTimePetition = this.timeNow();
            this.httpMetrics.updateTimers(HttpMetricsLabels.REQUEST_TIMER, endTimePetition - start);
         } catch (IllegalStateException | ProcessingException var17) {
            TimeoutType timeoutType = HttpStageUtil.findTimeoutType(var17);
            if (timeoutType == TimeoutType.NONE) {
               LOG.error(Errors.HTTP_41.getMessage(), var17);
               this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new OnRecordErrorException(Errors.HTTP_41, new Object[]{var17}));
            } else {
               LOG.error(Errors.HTTP_42.getMessage(), var17);
               this.errorRecordHandler.onError(Errors.HTTP_42, new Object[]{var17});
            }
         }
      }

      records = batch.getRecords();
      int recordNum = 0;

      while(records.hasNext()) {
         try {
            this.processResponse((Record)records.next(), (Future)responses.get(recordNum), this.conf.maxRequestCompletionSecs, false, start);
         } finally {
            ++recordNum;
         }
      }

   }

   private Invocation.Builder getBuilder(Record record) throws StageException {
      String resolvedUrl = this.httpClientCommon.getResolvedUrl(this.conf.resourceUrl, record);
      WebTarget target = this.httpClientCommon.getClient().target(resolvedUrl);
      if (this.httpClientCommon.requestContainsSensitiveInfo(this.conf.headers, null) && !target.getUri().getScheme().toLowerCase().startsWith("https")) {
         throw new StageException(Errors.HTTP_07, new Object[0]);
      } else {
         return target.request().property("jersey.config.client.oauth1.access.token", this.httpClientCommon.getAuthToken());
      }
   }

   private boolean waitTimeExpired(long start, long maxRequestCompletionSecs) {
      return this.timeNow() - start > maxRequestCompletionSecs * 1000L;
   }

   private void processResponse(Record record, Future responseFuture, long maxRequestCompletionSecs, boolean failOn403, long start) throws StageException {
      Response response = null;

      try {
         response = (Response)responseFuture.get(maxRequestCompletionSecs, TimeUnit.SECONDS);
         if (this.waitTimeExpired(start, maxRequestCompletionSecs)) {
            throw new SocketTimeoutException(TimeoutType.REQUEST.getMessage());
         }

         String responseBody = "";
         if (response.hasEntity()) {
            responseBody = (String)response.readEntity(String.class);
         }

         this.httpMetrics.updateGauge(HttpMetricsLabels.STATUS_COUNTER, Integer.toString(response.getStatus()));
         if (this.conf.client.useOAuth2 && response.getStatus() == 403 && !failOn403) {
            this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.TOKEN.getLabel());
            ++this.consecutiveTokenRenewals;
            HttpStageUtil.assertConsecutiveOAuth2TokenRenewalLimit(this.consecutiveTokenRenewals);
            HttpStageUtil.getNewOAuth2Token(this.conf.client.oauth2, this.httpClientCommon.getClient());
            this.processResponse(record, responseFuture, maxRequestCompletionSecs, false, start);
         } else if (response.getStatus() >= 200 && response.getStatus() < 300) {
            long endTimeRequest = this.timeNow();
            this.httpMetrics.updateTimers(HttpMetricsLabels.SUCCESSFUL_REQUEST_TIMER, endTimeRequest - start);
            this.consecutiveTokenRenewals = 0;
            if (this.conf.responseConf.sendResponseToOrigin) {
               if (ResponseType.SUCCESS_RECORDS.equals(this.conf.responseConf.responseType)) {
                  ((Target.Context)this.getContext()).toSourceResponse(record);
               } else {
                  ((Target.Context)this.getContext()).toSourceResponse(this.createResponseRecord(responseBody, response.getStatus()));
               }
            }
         } else {
            this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.STATUS.getLabel());
            this.consecutiveTokenRenewals = 0;
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HTTP_40, new Object[]{response.getStatus(), response.getStatusInfo().getReasonPhrase() + " " + responseBody}));
         }
      } catch (InterruptedException | ExecutionException | SocketTimeoutException | TimeoutException | StageException var16) {
         TimeoutType timeoutType = HttpStageUtil.findTimeoutType(var16);
         Errors error = Errors.HTTP_41;
         String timeoutMessage = var16.getMessage();
         if (timeoutType != TimeoutType.NONE) {
            error = Errors.HTTP_42;
            this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, timeoutType.getMetricsMessage());
         } else {
            this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.UNSPECIFIC.getLabel());
         }

         LOG.error(error.getMessage(), var16.toString(), var16);
         this.errorRecordHandler.onError(new OnRecordErrorException(record, error, new Object[]{timeoutMessage}));
      } finally {
         if (response != null) {
            response.close();
         }

      }

   }

   private String getContentType() {
      switch (this.conf.dataFormat) {
         case TEXT:
            return "text/plain";
         case BINARY:
            return "application/octet-stream";
         case JSON:
         case SDC_JSON:
            return "application/json";
         default:
            return "application/octet-stream";
      }
   }

   private Record createResponseRecord(String responseBody, int status) {
      Record responseRecord = ((Target.Context)this.getContext()).createRecord("responseRecord");
      responseRecord.set(Field.create(responseBody));
      responseRecord.getHeader().setAttribute("rawPayloadRecord", "true");
      responseRecord.getHeader().setAttribute("HTTP-Status", String.format("%d", status));
      return responseRecord;
   }

   public void destroy() {
      this.httpClientCommon.destroy();
      this.batchRequestExecutor.shutdownNow();
      super.destroy();
   }

   private Response callWithMaxResponseTime(Callable callable) throws TimeoutException, StageException {
      try {
         return (Response)this.batchRequestExecutor.submit(callable).get(this.conf.maxRequestCompletionSecs, TimeUnit.SECONDS);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
         throw new StageException(Errors.HTTP_43, new Object[]{var3});
      } catch (ExecutionException var4) {
         if (var4.getCause() instanceof StageException) {
            throw (StageException)var4.getCause();
         } else {
            throw new StageException(Errors.HTTP_44, new Object[]{var4});
         }
      }
   }
}
