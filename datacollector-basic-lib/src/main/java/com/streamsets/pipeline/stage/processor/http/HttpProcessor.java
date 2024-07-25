package com.streamsets.pipeline.stage.processor.http;

import com.google.api.client.util.Lists;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.HttpClientCommon;
import com.streamsets.pipeline.lib.http.HttpErrorLabels;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.origin.http.HttpResponseActionConfigBean;
import com.streamsets.pipeline.stage.origin.http.PaginationMode;
import com.streamsets.pipeline.stage.origin.http.ResponseAction;
import com.streamsets.pipeline.stage.util.http.HttpMetrics;
import com.streamsets.pipeline.stage.util.http.HttpMetricsLabels;
import com.streamsets.pipeline.stage.util.http.HttpStageLabel;
import com.streamsets.pipeline.stage.util.http.HttpStageUtil;
import com.streamsets.pipeline.stage.util.http.PassthroughAttributes;
import com.streamsets.pipeline.stage.util.http.TimeoutType;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.client.AsyncInvoker;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Link;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.StreamingOutput;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(HttpProcessor.class);
   private static final String REQUEST_BODY_CONFIG_NAME = "requestBody";
   private static final String RESOURCE_CONFIG_NAME = "resourceUrl";
   private static final String REQUEST_STATUS_CONFIG_NAME = "HTTP-Status";
   private static final String STOP_CONFIG_NAME = "stopCondition";
   private static final String PREFIX_CONFIG_NAME = "nextPageURLPrefix";
   private static final String START_AT = "startAt";
   private static final String SECURE_HEADERS_CONFIG_NAME = "secureHeaders";
   private static final Set LINK_PAGINATION;
   private Link next;
   private String resolvedUrl;
   private final HttpProcessorConfig conf;
   private final HttpClientCommon httpClientCommon;
   private DataParserFactory parserFactory;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private RateLimiter rateLimiter;
   private Response response;
   private boolean lastRequestTimedOut = false;
   private boolean batchWaitTimeExpired = false;
   private boolean haveMorePages;
   private boolean appliedRetryAction;
   private boolean appliedErrorAction;
   private boolean appliedPassthroughAction;
   private boolean errorRecordAlreadyRaised;
   private boolean renewedToken;
   private int consecutiveTokenRenewals = 0;
   private boolean propagatingAllRecordsInBatch;
   private HttpMetrics httpMetrics;
   private ELVars resourceVars;
   private ELVars bodyVars;
   private ELEval bodyEval;
   private ELEval resourceEval;
   private ELEval stopEval;
   private ELVars stopVars;
   private ELEval prefixEval;
   private ELVars prefixVars;
   private final Map resolvedRecords = new LinkedHashMap();
   private final Map recordsToResponseState = new HashMap();
   private final Map statusToActionConfigs = new HashMap();
   private HttpResponseActionConfigBean timeoutActionConfig;

   public HttpProcessor(HttpProcessorConfig conf) {
      this.conf = conf;
      this.httpClientCommon = new HttpClientCommon(conf.client);
      this.httpMetrics = new HttpMetrics(HttpStageLabel.PROCESSOR, conf.pagination.mode);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      double rateLimit = this.conf.rateLimit > 0 ? 1000.0 / (double)this.conf.rateLimit : Double.MAX_VALUE;
      this.rateLimiter = RateLimiter.create(rateLimit);
      this.httpClientCommon.init(issues, this.getContext());
      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, com.streamsets.pipeline.lib.http.Groups.HTTP.name(), "conf.dataFormatConfig", issues);
      this.conf.dataFormatRequest.dataGeneratorFormatConfig.init(this.getContext(), this.conf.dataFormatRequest.dataFormat, com.streamsets.pipeline.lib.http.Groups.HTTP.name(), "conf.dataFormatRequest.dataGeneratorFormatConfig", issues);
      this.bodyVars = ((Processor.Context)this.getContext()).createELVars();
      this.bodyEval = ((Processor.Context)this.getContext()).createELEval("requestBody");
      this.resourceVars = ((Processor.Context)this.getContext()).createELVars();
      this.resourceEval = ((Processor.Context)this.getContext()).createELEval("resourceUrl");
      this.stopVars = ((Processor.Context)this.getContext()).createELVars();
      this.stopEval = ((Processor.Context)this.getContext()).createELEval("stopCondition");
      this.prefixVars = ((Processor.Context)this.getContext()).createELVars();
      this.prefixEval = ((Processor.Context)this.getContext()).createELEval("nextPageURLPrefix");
      this.next = null;
      this.haveMorePages = false;
      HttpStageUtil.validateStatusActionConfigs(issues, this.getContext(), this.conf.responseStatusActionConfigs, this.statusToActionConfigs, "conf.responseStatusActionConfigs");
      this.timeoutActionConfig = this.conf.responseTimeoutActionConfig;
      issues.addAll(HttpStageUtil.loadSecureProperties(this.getContext(), this.conf.secureHeaders, "secureHeaders"));
      if (issues.isEmpty()) {
         this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
         this.generatorFactory = this.conf.dataFormatRequest.dataGeneratorFormatConfig.getDataGeneratorFactory();
         this.httpMetrics.init(this.getContext());
      }

      return issues;
   }

   protected long timeNow() {
      return System.currentTimeMillis();
   }

   public void destroy() {
      this.httpClientCommon.destroy();
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      super.destroy();
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      long startBatchTime = this.timeNow();
      if (this.conf.singleRequestPerBatch) {
         this.processOneRequestPerBatch(batch, batchMaker, startBatchTime);
      } else {
         this.processOneRequestPerRecord(batch, batchMaker, startBatchTime);
      }

   }

   private void processOneRequestPerRecord(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker, long startBatchTime) {
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         this.processRecordRequest((Record)records.next(), batchMaker, null, startBatchTime);
      }

   }

   private void processOneRequestPerBatch(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker, long startBatchTime) {
      if (batch.getRecords().hasNext()) {
         Record firstRecord = (Record)batch.getRecords().next();
         this.processRecordRequest(firstRecord, batchMaker, batch, startBatchTime);
      }
   }

   private void assertSensitiveInfoOverSSL(WebTarget target) {
      if (this.httpClientCommon.requestContainsSensitiveInfo(this.conf.headers, this.conf.requestBody) && !target.getUri().getScheme().toLowerCase().startsWith("https")) {
         throw new StageException(Errors.HTTP_07, new Object[0]);
      }
   }

   private void processRecordRequest(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker, @Nullable Batch batch, long startBatchTime) {
      this.resolvedRecords.clear();
      this.resetStorage();
      this.initPageOffset();
      long startRecordTime = this.timeNow();
      boolean uninterrupted = true;
      int countPages = this.conf.pagination.startAt;
      String initialResolvedURL = this.resolveInitialUrl(record);
      LOG.debug("Resolved HTTP Client URL: '{}'", initialResolvedURL);
      WebTarget target = this.httpClientCommon.getClient().target(initialResolvedURL);
      this.assertSensitiveInfoOverSSL(target);
      StreamingOutput bodyStreamer = null;
      if (this.conf.singleRequestPerBatch) {
         bodyStreamer = (outputStream) -> {
            try {
               DataGenerator dataGenerator = this.generatorFactory.getGenerator(outputStream);

               try {
                  Iterator records = batch.getRecords();

                  while(true) {
                     if (!records.hasNext()) {
                        dataGenerator.flush();
                        break;
                     }

                     dataGenerator.write((Record)records.next());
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
      }

      Record currentRecord = null;

      boolean close;
      ArrayList recordsPassthrough;
      do {
         List<Record> recordsResponse = new ArrayList();
         recordsPassthrough = new ArrayList();

         try {
            long startRequest = this.timeNow();
            if (this.conf.singleRequestPerBatch) {
               close = this.processResponse(record, batch, bodyStreamer, target, this.conf.maxRequestCompletionSecs, false, recordsResponse, recordsPassthrough, startBatchTime, startRecordTime);
            } else {
               close = this.processResponse(record, null, null, target, this.conf.maxRequestCompletionSecs, false, recordsResponse, recordsPassthrough, startBatchTime, startRecordTime);
            }

            this.httpMetrics.updateTimers(HttpMetricsLabels.SUCCESSFUL_REQUEST_TIMER, this.timeNow() - startRequest);
            if (this.conf.pagination.mode != PaginationMode.NONE && this.conf.multipleValuesBehavior != MultipleValuesBehavior.FIRST_ONLY && !this.appliedRetryAction && !this.appliedErrorAction && !this.appliedPassthroughAction && !this.errorRecordAlreadyRaised && !this.renewedToken) {
               boolean recordHasPaginationParseableContent = true;
               Record recordResp = null;
               List listResponse = null;
               String resultFieldPath = this.conf.pagination.keepAllFields ? this.conf.pagination.resultFieldPath : "";
               if (recordsResponse.isEmpty()) {
                  recordHasPaginationParseableContent = false;
               } else {
                  recordResp = (Record)recordsResponse.get(0);
                  recordHasPaginationParseableContent = this.recordHasPaginationParseableContent(recordResp, resultFieldPath);
               }

               int numRecordsLastRequest;
               if (recordHasPaginationParseableContent) {
                  listResponse = (List)recordResp.get(resultFieldPath).getValue();
                  numRecordsLastRequest = listResponse.size();
               } else if (recordResp == null) {
                  recordResp = ((Processor.Context)this.getContext()).createRecord("");
                  recordResp.set(Field.create(new ArrayList()));
                  numRecordsLastRequest = 0;
               } else {
                  numRecordsLastRequest = 1;
               }

               if (currentRecord == null) {
                  currentRecord = recordResp;
               } else if (recordHasPaginationParseableContent) {
                  ((List)currentRecord.get(resultFieldPath).getValue()).addAll(listResponse);
               }

               this.httpMetrics.updateTimerPagination(countPages == 1, this.timeNow() - startRequest);
               if (this.conf.pagination.mode == PaginationMode.BY_PAGE) {
                  ++countPages;
               } else {
                  countPages += numRecordsLastRequest;
               }

               String s = this.resolveNextPageUrl(countPages + "");
               if (s == null) {
                  close = true;
               } else {
                  target = this.httpClientCommon.getClient().target(s);
               }

               uninterrupted = ThreadUtil.sleep(this.conf.pagination.rateLimit);
            } else if (!this.renewedToken) {
               currentRecord = ((Processor.Context)this.getContext()).createRecord("");
               currentRecord.set(Field.create((List)recordsResponse.stream().map(Record::get).collect(Collectors.toList())));
            }
         } catch (OnRecordErrorException var26) {
            close = true;
            this.errorRecordAlreadyRaised = true;
            if (this.conf.singleRequestPerBatch) {
               this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), var26);
            } else {
               this.errorRecordHandler.onError(var26);
            }
         }
      } while(this.shouldMakeAnotherRequest(startBatchTime, uninterrupted, close, (ResponseState)this.recordsToResponseState.get(record)));

      boolean batchIsTimedOut = ((ResponseState)this.recordsToResponseState.get(record)).discardForBatchTimeout && !((ResponseState)this.recordsToResponseState.get(record)).discardedForBatchTimeout && !this.errorRecordAlreadyRaised;
      Iterator var28;
      if (batchIsTimedOut) {
         if (this.conf.singleRequestPerBatch) {
            LOG.warn("Batch Timed out. Sending all records to error stream as Single Request Per Batch is set to True.");
            this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new StageException(Errors.HTTP_67, new Object[]{this.getResponseStatus()}));
         } else {
            LOG.warn("Batch Timed out. Sending record to error stream.");
            this.errorRecordHandler.onError(Arrays.asList(record), new StageException(Errors.HTTP_67, new Object[]{this.getResponseStatus()}));
         }
      } else if (!this.errorRecordAlreadyRaised) {
         Record recToAdd;
         if (!this.appliedPassthroughAction) {
            if (this.response != null) {
               List addToBatchRecords;
               if (this.propagatingAllRecordsInBatch) {
                  addToBatchRecords = this.generateBatchRecordsToPropagateError(currentRecord, batch);
               } else {
                  addToBatchRecords = this.processRecord(currentRecord, record, this.response, batch);
               }

               var28 = addToBatchRecords.iterator();

               while(var28.hasNext()) {
                  recToAdd = (Record)var28.next();
                  batchMaker.addRecord(recToAdd);
               }
            }
         } else {
            var28 = recordsPassthrough.iterator();

            while(var28.hasNext()) {
               recToAdd = (Record)var28.next();
               batchMaker.addRecord(recToAdd);
            }
         }

         this.httpMetrics.updateTimers(HttpMetricsLabels.RECORD_TIMER, this.timeNow() - startRecordTime);
      }

      if (!this.resolvedRecords.isEmpty() && LOG.isDebugEnabled()) {
         var28 = this.resolvedRecords.entrySet().iterator();

         while(var28.hasNext()) {
            Map.Entry entry = (Map.Entry)var28.next();
            LOG.debug(String.format("Removing expired resolved record: %s a %s b %s c %s, %s", entry.getKey(), ((HeadersAndBody)entry.getValue()).requestBody, ((HeadersAndBody)entry.getValue()).contentType, ((HeadersAndBody)entry.getValue()).target, ((HeadersAndBody)entry.getValue()).method));
         }
      }

      this.resetStorage();
   }

   private List generateBatchRecordsToPropagateError(Record currentRecord, Batch batch) {
      Object currentRecordValue = currentRecord.get().getValue();
      List currentRecordList;
      if (currentRecordValue instanceof List) {
         currentRecordList = (List)currentRecordValue;
      } else {
         currentRecordList = Collections.singletonList(currentRecord.get());
      }

      Field errorField = (Field)currentRecordList.get(0);
      Iterator records = batch.getRecords();
      List result = new ArrayList();

      while(records.hasNext()) {
         Record outputRecord = this.createRecordWithResponseData((Record)records.next(), "clone", errorField, true);
         result.add(outputRecord);
      }

      return result;
   }

   private void initPageOffset() {
      switch (this.conf.pagination.mode) {
         case LINK_HEADER:
         case LINK_FIELD:
         case BY_OFFSET:
         case BY_PAGE:
            int startAt = this.conf.pagination.startAt;
            this.resourceVars.addVariable("startAt", startAt);
            this.bodyVars.addVariable("startAt", startAt);
         default:
      }
   }

   private void resetStorage() {
      this.resolvedRecords.clear();
      this.recordsToResponseState.clear();
      this.appliedRetryAction = false;
      this.appliedErrorAction = false;
      this.appliedPassthroughAction = false;
      this.errorRecordAlreadyRaised = false;
      this.batchWaitTimeExpired = false;
      this.renewedToken = false;
      this.propagatingAllRecordsInBatch = false;
   }

   @VisibleForTesting
   String resolveInitialUrl(Record record) {
      RecordEL.setRecordInContext(this.resourceVars, record);
      TimeEL.setCalendarInContext(this.resourceVars, Calendar.getInstance());
      TimeNowEL.setTimeNowInContext(this.resourceVars, new Date());
      return (String)this.resourceEval.eval(this.resourceVars, this.conf.resourceUrl, String.class);
   }

   @VisibleForTesting
   String resolveNextPageUrl(String sourceOffset) {
      String url;
      if (LINK_PAGINATION.contains(this.conf.pagination.mode) && this.next != null) {
         url = this.next.getUri().toString();
         this.setResolvedUrl(url);
      } else if (this.conf.pagination.mode != PaginationMode.BY_OFFSET && this.conf.pagination.mode != PaginationMode.BY_PAGE) {
         url = this.getResolvedUrl();
      } else {
         if (sourceOffset != null) {
            this.setPageOffset(sourceOffset);
         }

         url = (String)this.resourceEval.eval(this.resourceVars, this.conf.resourceUrl, String.class);
      }

      return url;
   }

   private void setPageOffset(String sourceOffset) {
      if (this.conf.pagination.mode != PaginationMode.NONE) {
         int startAt = this.conf.pagination.startAt;
         if (StringUtils.isNotEmpty(sourceOffset) && StringUtils.isNumeric(sourceOffset)) {
            startAt = Integer.parseInt(sourceOffset);
         }

         this.resourceVars.addVariable("startAt", startAt);
         this.bodyVars.addVariable("startAt", startAt);
      }
   }

   @VisibleForTesting
   int getCurrentPage() {
      if (this.bodyVars.hasVariable("startAt")) {
         return (Integer)this.bodyVars.getVariable("startAt");
      } else {
         return this.resourceVars.hasVariable("startAt") ? (Integer)this.resourceVars.getVariable("startAt") : 0;
      }
   }

   @VisibleForTesting
   void setResolvedUrl(String resolvedUrl) {
      this.resolvedUrl = resolvedUrl;
   }

   @VisibleForTesting
   String getResolvedUrl() {
      return this.resolvedUrl;
   }

   private boolean shouldMakeAnotherRequest(long start, boolean uninterrupted, boolean close, ResponseState responseState) {
      boolean waitTimeNotExp = !this.waitTimeExpired(start);
      if (!waitTimeNotExp) {
         responseState.discardForBatchTimeout = true;
         return false;
      } else if (this.errorRecordAlreadyRaised) {
         return false;
      } else {
         boolean thereIsNextLink = (this.conf.pagination.mode == PaginationMode.LINK_FIELD || this.conf.pagination.mode == PaginationMode.LINK_HEADER) && this.haveMorePages;
         boolean isLink = this.conf.pagination.mode == PaginationMode.BY_PAGE || this.conf.pagination.mode == PaginationMode.BY_OFFSET;
         HttpResponseActionConfigBean action = null;
         int retryCounter;
         if (responseState.lastRequestTimedOut && responseState.lastStatus == HttpProcessor.ResponseState.TIMEOUT_KEY) {
            action = this.timeoutActionConfig;
            retryCounter = (Integer)responseState.retryCountForStatus.getOrDefault(HttpProcessor.ResponseState.TIMEOUT_KEY, 0);
         } else {
            action = (HttpResponseActionConfigBean)this.statusToActionConfigs.get(responseState.lastStatus);
            retryCounter = (Integer)responseState.retryCountForStatus.getOrDefault(responseState.lastStatus, 0);
         }

         boolean numRetriesExceed = action != null && retryCounter >= action.getMaxNumRetries();
         boolean canPaginate = this.conf.pagination.mode != PaginationMode.NONE && this.conf.multipleValuesBehavior != MultipleValuesBehavior.FIRST_ONLY && (thereIsNextLink || isLink);
         boolean canContinue = canPaginate || action != null;
         boolean shouldRetry = waitTimeNotExp && uninterrupted && !this.appliedErrorAction && !this.appliedPassthroughAction && !close && canContinue && !numRetriesExceed || this.renewedToken;
         if (shouldRetry && !canPaginate) {
            String reasonRetry;
            if (this.renewedToken) {
               reasonRetry = HttpErrorLabels.TOKEN.getRetriesLabel();
            } else if (responseState.lastStatus == HttpProcessor.ResponseState.TIMEOUT_KEY) {
               reasonRetry = HttpErrorLabels.TIMEOUT.getRetriesLabel();
            } else {
               reasonRetry = HttpErrorLabels.UNSPECIFIC.getRetriesLabel();
            }

            this.httpMetrics.updateGauge(HttpMetricsLabels.RETRIES_COUNTER, reasonRetry);
         }

         return shouldRetry;
      }
   }

   private boolean waitTimeExpired(long start) {
      return this.timeNow() - start > (long)this.conf.basic.maxWaitTime;
   }

   private Future makeRequest(WebTarget target, Record record, @Nullable StreamingOutput bodyStreamer) {
      MultivaluedMap resolvedHeaders = this.httpClientCommon.resolveHeaders(this.conf.headers, this.conf.secureHeaders, record);
      String contentType = HttpStageUtil.getContentTypeWithDefault(resolvedHeaders, this.conf.defaultRequestContentType);
      AsyncInvoker asyncInvoker = target.request().property("jersey.config.client.oauth1.access.token", this.httpClientCommon.getAuthToken()).headers(resolvedHeaders).async();
      HttpMethod method = this.httpClientCommon.getHttpMethod(this.conf.httpMethod, this.conf.methodExpression, record);
      long startTime = this.timeNow();
      this.rateLimiter.acquire();
      Future futureResp;
      if (this.conf.singleRequestPerBatch) {
         if (method != HttpMethod.GET) {
            futureResp = asyncInvoker.method(method.getLabel(), Entity.entity(bodyStreamer, contentType));
         } else {
            futureResp = asyncInvoker.method(method.getLabel());
         }
      } else if (this.conf.requestBody != null && !this.conf.requestBody.isEmpty() && method != HttpMethod.GET) {
         RecordEL.setRecordInContext(this.bodyVars, record);
         String requestBody = (String)this.bodyEval.eval(this.bodyVars, this.conf.requestBody, String.class);
         this.resolvedRecords.put(record, new HeadersAndBody(resolvedHeaders, requestBody, contentType, method, target));
         futureResp = asyncInvoker.method(method.getLabel(), Entity.entity(requestBody, contentType));
      } else {
         this.resolvedRecords.put(record, new HeadersAndBody(resolvedHeaders, null, null, method, target));
         futureResp = asyncInvoker.method(method.getLabel());
      }

      LOG.debug("Built request in {} ms", System.currentTimeMillis() - startTime);
      return futureResp;
   }

   private boolean processResponse(Record record, Batch batch, StreamingOutput bodyStreamer, WebTarget target, long maxRequestCompletionSecs, boolean failOn403, List recordsResponse, List recordsPassthrough, long startBatchTime, long startRecordTime) {
      this.appliedRetryAction = false;
      this.appliedErrorAction = false;
      this.appliedPassthroughAction = false;
      this.errorRecordAlreadyRaised = false;
      this.batchWaitTimeExpired = false;
      this.renewedToken = false;
      long startRecordRequest = this.timeNow();
      Future responseFuture;
      if (this.conf.singleRequestPerBatch) {
         responseFuture = this.makeRequest(target, record, bodyStreamer);
      } else {
         responseFuture = this.makeRequest(target, record, null);
      }

      ResponseState responseState;
      if (this.recordsToResponseState.containsKey(record)) {
         responseState = (ResponseState)this.recordsToResponseState.get(record);
         LOG.debug("Retrieved response in {} ms", System.currentTimeMillis() - startRecordTime);
      } else {
         LOG.debug("Response not retrieved. Elapsed time: {} ms", System.currentTimeMillis() - startRecordTime);
         responseState = new ResponseState();
      }

      this.httpMetrics.updateTimers(HttpMetricsLabels.REQUEST_TIMER, this.timeNow() - startRecordRequest);
      Response recordResponse = null;

      boolean var31;
      try {
         int retryCounter;
         long backoffIntervalExponential;
         long backoffIntervalLinear;
         AtomicInteger retryCountObj;
         AtomicLong backoffExp;
         AtomicLong backoffLin;
         TimeoutType timeoutType;
         boolean close;
         try {
            recordResponse = (Response)responseFuture.get(maxRequestCompletionSecs, TimeUnit.SECONDS);
            if (this.waitTimeExpired(startBatchTime)) {
               this.batchWaitTimeExpired = true;
               throw new SocketTimeoutException(TimeoutType.RECORD.getMessage());
            }

            this.setResponse(recordResponse);
            InputStream responseBody = null;
            if (recordResponse.hasEntity()) {
               responseBody = (InputStream)recordResponse.readEntity(InputStream.class);
            }

            HttpResponseActionConfigBean action = (HttpResponseActionConfigBean)this.statusToActionConfigs.get(recordResponse.getStatus());
            int responseStatus = recordResponse.getStatus();
            this.httpMetrics.updateGauge(HttpMetricsLabels.STATUS_COUNTER, Integer.toString(responseStatus));
            if (this.conf.client.useOAuth2 && (recordResponse.getStatus() == 403 || recordResponse.getStatus() == 401) && !failOn403) {
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.TOKEN.getLabel());
               ++this.consecutiveTokenRenewals;
               HttpStageUtil.assertConsecutiveOAuth2TokenRenewalLimit(this.consecutiveTokenRenewals);
               HttpStageUtil.getNewOAuth2Token(this.conf.client.oauth2, this.httpClientCommon.getClient());
               this.renewedToken = true;
               close = false;
               return close;
            }

            if (responseStatus >= 200 && responseStatus < 300) {
               this.consecutiveTokenRenewals = 0;
            } else {
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.STATUS.getLabel());
               this.consecutiveTokenRenewals = 0;
               this.resolvedRecords.remove(record);
               if (action == null) {
                  if (!this.conf.propagateAllHttpResponses) {
                     throw new OnRecordErrorException(record, Errors.HTTP_01, new Object[]{recordResponse.getStatus(), recordResponse.getStatusInfo().getReasonPhrase() + " " + responseBody});
                  }

                  Map mapFields = new HashMap();
                  String responseBodyString = this.extractResponseBodyStr(recordResponse);
                  mapFields.put(this.conf.errorResponseField, Field.create(responseBodyString));
                  Record r = ((Processor.Context)this.getContext()).createRecord("");
                  r.set(Field.create(mapFields));
                  this.createResponseHeaders(r, recordResponse);
                  r.getHeader().setAttribute("HTTP-Status", String.format("%d", this.getResponse().getStatus()));
                  recordsResponse.add(r);
                  if (this.conf.singleRequestPerBatch) {
                     this.propagatingAllRecordsInBatch = true;
                  }

                  boolean var25 = false;
                  return var25;
               }

               close = !responseState.retryCountForStatus.containsKey(responseStatus);
               retryCounter = (Integer)responseState.retryCountForStatus.getOrDefault(responseStatus, 0);
               backoffIntervalExponential = (Long)responseState.backoffIntervalExponentialForStatus.getOrDefault(responseStatus, 0L);
               backoffIntervalLinear = (Long)responseState.backoffIntervalLinearForStatus.getOrDefault(responseStatus, 0L);
               retryCountObj = new AtomicInteger(retryCounter);
               backoffExp = new AtomicLong(backoffIntervalExponential);
               backoffLin = new AtomicLong(backoffIntervalLinear);
               String responseBodyString = this.extractResponseBodyStr(recordResponse);
               this.applyResponseAction(action, close, (input) -> {
                  return new StageException(Errors.HTTP_14, new Object[]{responseStatus, responseBodyString});
               }, retryCountObj, backoffLin, backoffExp, record, batch, String.format("action defined for status %d (response: %s)", responseStatus, responseBodyString), recordsPassthrough, false, null);
               responseState.retryCountForStatus.put(responseStatus, retryCountObj.get());
               responseState.backoffIntervalExponentialForStatus.put(responseStatus, backoffExp.get());
               responseState.backoffIntervalLinearForStatus.put(responseStatus, backoffLin.get());
               responseState.lastRequestTimedOut = true;
               this.appliedRetryAction = action.getAction() == ResponseAction.RETRY_EXPONENTIAL_BACKOFF || action.getAction() == ResponseAction.RETRY_LINEAR_BACKOFF || action.getAction() == ResponseAction.RETRY_IMMEDIATELY;
               if (this.appliedRetryAction) {
                  this.httpMetrics.updateGauge(HttpMetricsLabels.RETRIES_COUNTER, HttpErrorLabels.STATUS.getRetriesLabel());
               }
            }

            this.resolvedRecords.remove(record);
            close = false;
            if (action == null) {
               close = this.parseResponse(record, responseBody, recordsResponse);
            }

            Record recordEmpty;
            if (this.conf.httpMethod != HttpMethod.HEAD && responseBody == null && responseStatus != 204) {
               if (responseStatus < 200 || responseStatus >= 300) {
                  throw new OnRecordErrorException(record, Errors.HTTP_34, new Object[]{responseStatus});
               }

               recordEmpty = ((Processor.Context)this.getContext()).createRecord("");
               recordEmpty.set(Field.create(new HashMap()));
               recordsResponse.add(recordEmpty);
               close = true;
            } else if (responseStatus == 204 && recordsResponse.isEmpty()) {
               if (this.conf.singleRequestPerBatch) {
                  recordEmpty = ((Processor.Context)this.getContext()).createRecord("");
                  List inRecords = (List)Lists.newArrayList(batch.getRecords()).stream().map(Record::get).collect(Collectors.toList());
                  recordEmpty.set(Field.create(inRecords));
               } else {
                  recordEmpty = ((Processor.Context)this.getContext()).cloneRecord(record, "clone");
               }

               recordsResponse.add(recordEmpty);
            }

            responseState.lastRequestTimedOut = false;
            responseState.lastStatus = responseStatus;
            boolean var52 = close;
            return var52;
         } catch (ExecutionException | TimeoutException | SocketTimeoutException | InterruptedException var37) {
            responseState.lastRequestTimedOut = true;
            responseState.lastStatus = HttpProcessor.ResponseState.TIMEOUT_KEY;
            timeoutType = HttpStageUtil.findTimeoutType(var37);
            if (timeoutType == TimeoutType.NONE) {
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.UNSPECIFIC.getLabel());
               responseState.lastRequestTimedOut = false;
               LOG.error(Errors.HTTP_03.getMessage(), new Object[]{this.getResponseStatus(), var37.toString(), var37});
               throw new OnRecordErrorException(record, Errors.HTTP_03, new Object[]{this.getResponseStatus(), var37.toString()});
            }
         } catch (OnRecordErrorException var38) {
            throw var38;
         } catch (Exception var39) {
            LOG.error(String.format("ProcessingException attempting to make request in HttpClientSource: %s", var39.getMessage()), var39);
            Throwable cause = var39.getCause();
            Throwable reportEx = cause != null ? cause : var39;
            StageException stageException = new StageException(Errors.HTTP_32, new Object[]{this.getResponseStatus(), ((Throwable)reportEx).toString(), reportEx});
            LOG.error(stageException.getMessage());
            throw stageException;
         }

         this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, timeoutType.getMetricsMessage());
         if (timeoutType == TimeoutType.RECORD) {
            responseState.discardedForBatchTimeout = true;
            if (this.conf.singleRequestPerBatch) {
               LOG.warn("Batch Timed out. Sending all records to error stream as Single Request Per Batch is set to True.");
               this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new StageException(Errors.HTTP_67, new Object[]{this.getResponseStatus()}));
            } else {
               LOG.warn("Batch Timed out. Sending record to error stream.");
               this.errorRecordHandler.onError(Arrays.asList(record), new StageException(Errors.HTTP_67, new Object[]{this.getResponseStatus()}));
            }

            boolean var44 = true;
            return var44;
         }

         HttpResponseActionConfigBean actionConf = this.timeoutActionConfig;
         close = !responseState.retryCountForStatus.containsKey(HttpProcessor.ResponseState.TIMEOUT_KEY);
         retryCounter = (Integer)responseState.retryCountForStatus.getOrDefault(HttpProcessor.ResponseState.TIMEOUT_KEY, 0);
         backoffIntervalExponential = (Long)responseState.backoffIntervalExponentialForStatus.getOrDefault(HttpProcessor.ResponseState.TIMEOUT_KEY, 0L);
         backoffIntervalLinear = (Long)responseState.backoffIntervalLinearForStatus.getOrDefault(HttpProcessor.ResponseState.TIMEOUT_KEY, 0L);
         retryCountObj = new AtomicInteger(retryCounter);
         backoffExp = new AtomicLong(backoffIntervalExponential);
         backoffLin = new AtomicLong(backoffIntervalLinear);
         this.applyResponseAction(actionConf, close, (input) -> {
            return new StageException(Errors.HTTP_18, new Object[]{""});
         }, retryCountObj, backoffLin, backoffExp, record, batch, "action defined for timeout", recordsPassthrough, true, timeoutType);
         responseState.retryCountForStatus.put(HttpProcessor.ResponseState.TIMEOUT_KEY, retryCountObj.get());
         responseState.backoffIntervalExponentialForStatus.put(HttpProcessor.ResponseState.TIMEOUT_KEY, backoffExp.get());
         responseState.backoffIntervalLinearForStatus.put(HttpProcessor.ResponseState.TIMEOUT_KEY, backoffLin.get());
         var31 = false;
      } finally {
         this.recordsToResponseState.put(record, responseState);
         if (recordResponse != null) {
            recordResponse.close();
         }

      }

      return var31;
   }

   private String extractResponseBodyStr(Response response) {
      String bodyStr = "";
      if (response != null) {
         try {
            bodyStr = (String)response.readEntity(String.class);
         } catch (ProcessingException var4) {
            if (LOG.isWarnEnabled()) {
               LOG.warn("IOException attempting to read response stream to String: {}", var4.getMessage(), var4);
            }
         }
      }

      return bodyStr;
   }

   private boolean parseResponse(Record inRecord, InputStream response, List parsedRecords) {
      boolean close = false;
      if (this.conf.httpMethod == HttpMethod.HEAD) {
         Record record = ((Processor.Context)this.getContext()).createRecord("");
         record.set(Field.create(new HashMap()));
         parsedRecords.add(record);
      } else if (response != null) {
         try {
            DataParser parser = this.parserFactory.getParser("", response, "0");

            try {
               Record record = parser.parse();
               if (this.conf.pagination.mode == PaginationMode.LINK_FIELD) {
                  RecordEL.setRecordInContext(this.stopVars, record);
                  this.haveMorePages = !(Boolean)this.stopEval.eval(this.stopVars, this.conf.pagination.stopCondition, Boolean.class);
                  RecordEL.setRecordInContext(this.prefixVars, inRecord);
                  if (this.haveMorePages) {
                     String nextPageURLPrefix = StringUtils.isNotBlank(this.conf.pagination.nextPageURLPrefix) ? (String)this.prefixEval.eval(this.prefixVars, this.conf.pagination.nextPageURLPrefix, String.class) : "";
                     if (!record.has(this.conf.pagination.nextPageFieldPath)) {
                        throw new StageException(Errors.HTTP_66, new Object[]{this.getResponseStatus(), this.conf.pagination.nextPageFieldPath});
                     }

                     String nextPageFieldValue = record.get(this.conf.pagination.nextPageFieldPath).getValueAsString();
                     String nextPageURL = nextPageFieldValue.startsWith(nextPageURLPrefix) ? nextPageFieldValue : nextPageURLPrefix.concat(nextPageFieldValue);
                     this.next = Link.fromUri(HttpStageUtil.encodeUrl(nextPageURL)).build(new Object[0]);
                  } else {
                     this.next = null;
                  }
               }

               if (this.conf.pagination.mode == PaginationMode.LINK_HEADER) {
                  this.next = this.getResponse().getLink("next");
                  this.haveMorePages = this.next != null;
               }

               for(int parsedRecordIndex = 0; record != null; record = parser.parse()) {
                  if (this.conf.dataFormat == DataFormat.TEXT) {
                     Record rec = this.conf.singleRequestPerBatch ? ((Processor.Context)this.getContext()).createRecord("") : ((Processor.Context)this.getContext()).cloneRecord(inRecord, String.valueOf(parsedRecordIndex++));
                     rec.set(record.get("/text"));
                     parsedRecords.add(rec);
                  } else if (this.conf.dataFormat != DataFormat.JSON && this.conf.dataFormat != DataFormat.XML) {
                     parsedRecords.add(record);
                  } else if (record.get().getValue() instanceof List) {
                     List<Field> recordList = record.get().getValueAsList();
                     close |= recordList.isEmpty();
                     if (!recordList.isEmpty()) {
                        if (this.conf.pagination.resultFieldPath.equals("/")) {
                           parsedRecords.add(record);
                        } else {
                           recordList.forEach((r) -> {
                              Record parsedRecord = ((Processor.Context)this.getContext()).createRecord("");
                              parsedRecord.set(r);
                              parsedRecords.add(parsedRecord);
                           });
                        }
                     }
                  } else if (this.parsePaginatedRecord(parsedRecords, record)) {
                     close = true;
                  }
               }
            } catch (Throwable var11) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (DataParserException | IOException var12) {
            close = true;
            throw new OnRecordErrorException(inRecord, Errors.HTTP_00, new Object[]{this.getResponseStatus(), var12.toString()});
         }
      }

      return close;
   }

   private boolean parsePaginatedRecord(List records, Record record) {
      boolean close = false;
      if (this.conf.pagination.mode != PaginationMode.NONE) {
         close = !this.recordHasPaginationParseableContent(record);
      }

      if (this.conf.pagination.mode != PaginationMode.NONE && !this.conf.pagination.keepAllFields) {
         Record recordPag = ((Processor.Context)this.getContext()).createRecord("");
         recordPag.set(record.get(this.conf.pagination.resultFieldPath));
         records.add(recordPag);
      } else {
         records.add(record);
      }

      return close;
   }

   private boolean recordHasPaginationParseableContent(Record record) {
      return this.recordHasPaginationParseableContent(record, this.conf.pagination.resultFieldPath);
   }

   private boolean recordHasPaginationParseableContent(Record record, String fieldPath) {
      boolean recordHasPaginationParseableContent = false;
      Field field = record.get(fieldPath);
      if (field != null) {
         Object object = field.getValue();
         if (object != null) {
            if (object instanceof List) {
               List value = (List)object;
               if (!value.isEmpty()) {
                  recordHasPaginationParseableContent = true;
               } else {
                  LOG.warn("Ignoring record on pagination because its expected content list is empty: [" + fieldPath + "]" + record);
               }
            } else {
               LOG.warn("Ignoring record on pagination because its expected list content is not a list: [" + fieldPath + "]" + record);
            }
         } else {
            LOG.warn("Ignoring record on pagination because the expected content has no value: [" + fieldPath + "]" + record);
         }
      } else {
         LOG.warn("Ignoring record on pagination because it does not have the expected content: [" + fieldPath + "]" + record);
      }

      return recordHasPaginationParseableContent;
   }

   private Field createResponseHeaders(Record record, Response response) {
      Field field = null;
      if (this.conf.headerOutputLocation != HeaderOutputLocation.NONE) {
         Record.Header header = record.getHeader();
         header.setAttribute("HTTP-Status", String.format("%d", response.getStatus()));
         if (this.conf.headerOutputLocation == HeaderOutputLocation.FIELD) {
            field = this.createResponseHeaderField(record, response);
         } else if (this.conf.headerOutputLocation == HeaderOutputLocation.HEADER) {
            this.createResponseHeaderToRecordHeader(response, header);
         }
      }

      return field;
   }

   private Field createResponseHeaderField(Record record, Response response) {
      if (record.has(this.conf.headerOutputField)) {
         throw new StageException(Errors.HTTP_11, new Object[]{this.getResponseStatus(response), this.conf.headerOutputField});
      } else {
         Map headers = new HashMap(response.getStringHeaders().size());
         Iterator var4 = response.getStringHeaders().entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            if (!((List)entry.getValue()).isEmpty()) {
               String firstValue = (String)((List)entry.getValue()).get(0);
               headers.put((String)entry.getKey(), Field.create(firstValue));
            }
         }

         return Field.create(headers);
      }
   }

   private void createResponseHeaderToRecordHeader(Response response, Record.Header header) {
      Iterator var3 = response.getStringHeaders().entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         if (!((List)entry.getValue()).isEmpty()) {
            String firstValue = (String)((List)entry.getValue()).get(0);
            header.setAttribute(this.conf.headerAttributePrefix + (String)entry.getKey(), firstValue);
         }
      }

   }

   private void applyResponseAction(HttpResponseActionConfigBean actionConfiguration, boolean firstOccurence, Function createConfiguredErrorFunction, AtomicInteger retryCount, AtomicLong backoffIntervalLinear, AtomicLong backoffIntervalExponential, Record inputRecord, @Nullable Batch inputBatch, String errorRecordMessage, List recordsPassthrough, boolean forTimeout, TimeoutType timeoutType) {
      PassthroughAttributes passthroughAttributes = HttpStageUtil.applyResponseAction(actionConfiguration, firstOccurence, createConfiguredErrorFunction, retryCount, backoffIntervalLinear, backoffIntervalExponential, inputRecord, errorRecordMessage, forTimeout, timeoutType);
      if (passthroughAttributes != null) {
         if (this.conf.singleRequestPerBatch) {
            this.handleBatchPassthrough(actionConfiguration, passthroughAttributes, inputBatch, recordsPassthrough);
         } else {
            this.handleRecordPassthrough(actionConfiguration, passthroughAttributes, inputRecord, recordsPassthrough);
         }

      }
   }

   private void handleBatchPassthrough(HttpResponseActionConfigBean actionConfiguration, PassthroughAttributes passthroughAttributes, Batch batch, List recordsPassthrough) {
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         this.handleRecordPassthrough(actionConfiguration, passthroughAttributes, (Record)records.next(), recordsPassthrough);
      }

   }

   private void handleRecordPassthrough(HttpResponseActionConfigBean actionConfiguration, PassthroughAttributes passthroughAttributes, Record inputRecord, List recordsPassthrough) {
      if (passthroughAttributes.isSendToOutput() || passthroughAttributes.isSendToError()) {
         inputRecord.getHeader().setAttribute("httpClientError", passthroughAttributes.getError().getMessage());
         inputRecord.getHeader().setAttribute("httpClientStatus", "" + passthroughAttributes.getStatus());
         if (passthroughAttributes.getTimeoutType() != null && !passthroughAttributes.getTimeoutType().equals(TimeoutType.NONE)) {
            inputRecord.getHeader().setAttribute("httpClientTimeoutType", "" + passthroughAttributes.getTimeoutType().getReason());
         }

         inputRecord.getHeader().setAttribute("httpClientLastAction", passthroughAttributes.getAction().getLabel());
         inputRecord.getHeader().setAttribute("httpClientRetries", String.format("%d out of %d", passthroughAttributes.getRetries(), actionConfiguration.getMaxNumRetries()));
         Record cloneRecord;
         if (passthroughAttributes.isSendToOutput()) {
            this.appliedPassthroughAction = true;
            recordsPassthrough.add(inputRecord);
            if (passthroughAttributes.isSendToError()) {
               cloneRecord = ((Processor.Context)this.getContext()).cloneRecord(inputRecord, "clone");
               ((Processor.Context)this.getContext()).reportError(Errors.HTTP_103, new Object[]{passthroughAttributes.getError(), cloneRecord});
            }
         } else if (passthroughAttributes.isSendToError()) {
            this.appliedErrorAction = true;
            this.errorRecordAlreadyRaised = true;
            cloneRecord = ((Processor.Context)this.getContext()).cloneRecord(inputRecord, "clone");
            this.errorRecordHandler.onError(new OnRecordErrorException(cloneRecord, passthroughAttributes.getError(), new Object[0]));
         }
      }

   }

   private List processRecord(Record currentRecord, Record inRec, Response response, @Nullable Batch batch) {
      List recordsProcessed = new ArrayList();
      if (currentRecord == null) {
         return recordsProcessed;
      } else {
         Record firstRecord = currentRecord;
         Field field = inRec.get();
         if (field == null) {
            throw new OnRecordErrorException(inRec, Errors.HTTP_65, new Object[]{this.getResponseStatus(response), this.conf.outputField, inRec.getHeader().getSourceId()});
         } else {
            try {
               String parserId = String.format("%s_%s_%s", ((Processor.Context)this.getContext()).getStageInfo().getInstanceName(), firstRecord.getHeader().getSourceId(), this.conf.outputField);
               switch (field.getType()) {
                  case FILE_REF:
                     currentRecord = this.parseFileRefRecord(inRec, response, field, parserId);
                  case LIST_MAP:
                  case LIST:
                  case MAP:
                  case STRING:
                  case BYTE_ARRAY:
                     Object currentRecordValue = currentRecord.get().getValue();
                     List currentRecordList;
                     if (currentRecordValue instanceof List) {
                        currentRecordList = (List)currentRecordValue;
                     } else {
                        currentRecordList = Collections.singletonList(currentRecord.get());
                     }

                     Iterator records;
                     if (!this.appliedPassthroughAction && !this.appliedErrorAction && !this.errorRecordAlreadyRaised) {
                        Record recToAddToBatch;
                        if (currentRecordList.isEmpty()) {
                           if (!this.batchWaitTimeExpired) {
                              switch (this.conf.missingValuesBehavior) {
                                 case SEND_TO_ERROR:
                                    LOG.error(Errors.HTTP_68.getMessage(), this.getResponseStatus(response));
                                    if (this.conf.singleRequestPerBatch) {
                                       this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new OnRecordErrorException(Errors.HTTP_68, new Object[]{this.getResponseStatus(response)}));
                                    } else {
                                       this.errorRecordHandler.onError(new OnRecordErrorException(((Processor.Context)this.getContext()).cloneRecord(inRec, "clone"), Errors.HTTP_68, new Object[]{this.getResponseStatus(response)}));
                                    }
                                    break;
                                 case PASS_RECORD_ON:
                                    if (this.conf.singleRequestPerBatch) {
                                       records = batch.getRecords();

                                       while(records.hasNext()) {
                                          recToAddToBatch = ((Processor.Context)this.getContext()).cloneRecord((Record)records.next(), "clone");
                                          recordsProcessed.add(recToAddToBatch);
                                       }

                                       return recordsProcessed;
                                    } else {
                                       recToAddToBatch = ((Processor.Context)this.getContext()).cloneRecord(inRec, "clone");
                                       recordsProcessed.add(recToAddToBatch);
                                       break;
                                    }
                                 default:
                                    throw new IllegalStateException("Unknown missing value behavior: " + this.conf.missingValuesBehavior);
                              }
                           }
                        } else {
                           boolean withInputData = !this.conf.singleRequestPerBatch;
                           switch (this.conf.multipleValuesBehavior) {
                              case FIRST_ONLY:
                                 recToAddToBatch = this.createRecordWithResponseData(inRec, "clone", (Field)currentRecordList.get(0), withInputData);
                                 recordsProcessed.add(recToAddToBatch);
                                 break;
                              case ALL_AS_LIST:
                                 recToAddToBatch = this.createRecordWithResponseData(inRec, "clone", Field.create(currentRecordList), withInputData);
                                 recordsProcessed.add(recToAddToBatch);
                                 break;
                              case SPLIT_INTO_MULTIPLE_RECORDS:
                                 int recordsProcessedIndex = 0;
                                 Iterator var14 = currentRecordList.iterator();

                                 while(var14.hasNext()) {
                                    Field value = (Field)var14.next();
                                    String sourceIdPostfix = String.valueOf(recordsProcessedIndex++);
                                    recToAddToBatch = this.createRecordWithResponseData(inRec, sourceIdPostfix, value, withInputData);
                                    recordsProcessed.add(recToAddToBatch);
                                 }
                           }
                        }
                     } else if (this.appliedPassthroughAction) {
                        if (this.conf.singleRequestPerBatch) {
                           records = batch.getRecords();

                           while(records.hasNext()) {
                              recordsProcessed.add((Record)records.next());
                           }
                        } else {
                           recordsProcessed.add(inRec);
                        }
                     }

                     return recordsProcessed;
                  default:
                     throw new OnRecordErrorException(inRec, Errors.HTTP_61, new Object[]{this.getResponseStatus(response), this.conf.outputField, field.getType().name()});
               }
            } catch (DataParserException var17) {
               throw new OnRecordErrorException(inRec, Errors.HTTP_61, new Object[]{this.getResponseStatus(response), this.conf.outputField, inRec.getHeader().getSourceId(), var17.toString(), var17});
            }
         }
      }
   }

   private Record createRecordWithResponseData(Record requestRecord, String recordSourceIdPostFix, Field outputData, boolean withInputData) {
      Map fieldsMap = new HashMap();
      Record recToAddToBatch;
      if (!withInputData) {
         recToAddToBatch = ((Processor.Context)this.getContext()).createRecord("");
      } else {
         fieldsMap.putAll((Map)requestRecord.get().getValue());
         recToAddToBatch = ((Processor.Context)this.getContext()).cloneRecord(requestRecord, recordSourceIdPostFix);
      }

      fieldsMap.put(this.conf.outputField.replace("/", ""), outputData);
      Field resFieldHeaders;
      if ((resFieldHeaders = this.createResponseHeaders(recToAddToBatch, this.response)) != null) {
         fieldsMap.put(this.conf.headerOutputField.replace("/", ""), resFieldHeaders);
      }

      recToAddToBatch.set(Field.create(fieldsMap));
      return recToAddToBatch;
   }

   private Record parseFileRefRecord(Record inRec, Response response, Field field, String parserId) {
      try {
         InputStream inputStream = (InputStream)field.getValueAsFileRef().createInputStream(this.getContext(), InputStream.class);
         byte[] fieldData = IOUtils.toByteArray(inputStream);
         DataParser parser = this.parserFactory.getParser(parserId, fieldData);

         Record currentRecord;
         try {
            currentRecord = parser.parse();
         } catch (Throwable var12) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (parser != null) {
            parser.close();
         }

         return currentRecord;
      } catch (IOException var13) {
         throw new OnRecordErrorException(inRec, Errors.HTTP_64, new Object[]{this.getResponseStatus(response), this.conf.outputField, inRec.getHeader().getSourceId(), var13.getMessage(), var13});
      }
   }

   Response getResponse() {
      return this.response;
   }

   void setResponse(Response response) {
      this.response = response;
   }

   String getResponseStatus() {
      return this.getResponse() == null ? "NULL" : String.valueOf(this.getResponse().getStatus());
   }

   String getResponseStatus(Response response) {
      return response == null ? "NULL" : String.valueOf(response.getStatus());
   }

   static {
      LINK_PAGINATION = ImmutableSet.of(PaginationMode.LINK_HEADER, PaginationMode.LINK_FIELD);
   }

   private static class ResponseState {
      public static final Integer TIMEOUT_KEY = -1;
      private Map backoffIntervalExponentialForStatus;
      private Map backoffIntervalLinearForStatus;
      private Map retryCountForStatus;
      private int lastStatus;
      private boolean lastRequestTimedOut;
      private boolean discardForBatchTimeout;
      private boolean discardedForBatchTimeout;

      private ResponseState() {
         this.backoffIntervalExponentialForStatus = new HashMap();
         this.backoffIntervalLinearForStatus = new HashMap();
         this.retryCountForStatus = new HashMap();
         this.lastStatus = 0;
         this.discardForBatchTimeout = false;
         this.discardedForBatchTimeout = false;
      }

      public String toString() {
         return "ResponseState {backoffIntervalLinear=" + StringUtils.join(new Object[]{this.backoffIntervalLinearForStatus, " - "}) + " - backoffIntervalExponential=" + StringUtils.join(new Object[]{this.backoffIntervalExponentialForStatus, " - "}) + " - retryCount=" + StringUtils.join(new Object[]{this.retryCountForStatus, " - "}) + " - lastStatus=" + this.lastStatus + " - lastRequestTimedOut=" + this.lastRequestTimedOut + " - discardForBatchTimeout=" + this.discardForBatchTimeout + " - discardedForBatchTimeout=" + this.discardedForBatchTimeout + " - }";
      }

      // $FF: synthetic method
      ResponseState(Object x0) {
         this();
      }
   }
}
