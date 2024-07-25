package com.streamsets.pipeline.stage.origin.http;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableSet;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hasher;
import com.google.common.hash.Hashing;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.HttpClientCommon;
import com.streamsets.pipeline.lib.http.HttpErrorLabels;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.util.http.HttpMetrics;
import com.streamsets.pipeline.stage.util.http.HttpMetricsLabels;
import com.streamsets.pipeline.stage.util.http.HttpStageLabel;
import com.streamsets.pipeline.stage.util.http.HttpStageUtil;
import com.streamsets.pipeline.stage.util.http.SecurePropertyConfig;
import com.streamsets.pipeline.stage.util.http.TimeoutType;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.nio.charset.Charset;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Link;
import javax.ws.rs.core.MultivaluedHashMap;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import org.apache.commons.lang.StringUtils;
import org.glassfish.jersey.client.oauth1.AccessToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpClientSource extends BaseSource {
   static final String START_AT = "startAt";
   private static final Logger LOG = LoggerFactory.getLogger(HttpClientSource.class);
   private static final Set LINK_PAGINATION;
   private static final int SLEEP_TIME_WAITING_FOR_BATCH_SIZE_MS = 100;
   private static final String RESOURCE_CONFIG_NAME = "resourceUrl";
   private static final String REQUEST_BODY_CONFIG_NAME = "requestBody";
   private static final String HEADER_CONFIG_NAME = "headers";
   private static final String STOP_CONFIG_NAME = "stopCondition";
   private static final String DATA_FORMAT_CONFIG_PREFIX = "conf.dataFormatConfig.";
   private static final String TLS_CONFIG_PREFIX = "conf.tlsConfig.";
   private static final String BASIC_CONFIG_PREFIX = "conf.basic.";
   private static final String VAULT_EL_PREFIX = "vault:";
   private static final HashFunction HF;
   private static final String REQUEST_STATUS_CONFIG_NAME = "HTTP-Status";
   private static final String SECURE_HEADERS_CONFIG_NAME = "secureHeaders";
   private final HttpClientConfigBean conf;
   private Hasher hasher;
   private AccessToken authToken;
   private ClientBuilder clientBuilder;
   private Client client;
   private Response response;
   private int recordCount;
   private long lastRequestCompletedTime = -1L;
   private boolean lastRequestTimedOut = false;
   private String resolvedUrl;
   private String currentParameterHash;
   private ELVars resourceVars;
   private ELVars bodyVars;
   private ELVars headerVars;
   private ELVars stopVars;
   private ELEval resourceEval;
   private ELEval bodyEval;
   private ELEval headerEval;
   private ELEval stopEval;
   private DataParserFactory parserFactory;
   private ErrorRecordHandler errorRecordHandler;
   private Link next;
   private boolean haveMorePages;
   private DataParser parser = null;
   private long backoffIntervalLinear = 0L;
   private long backoffIntervalExponential = 0L;
   private int lastStatus = 0;
   private int retryCount = 0;
   private boolean checkBatchSize = true;
   private Map statusToActionConfigs = new HashMap();
   private HttpResponseActionConfigBean timeoutActionConfig;
   private TimeoutType timeoutType = null;
   private final HttpClientCommon clientCommon;
   private boolean endOfTheBatch = false;
   private HttpMetrics httpMetrics;

   public HttpClientSource(HttpClientConfigBean conf) {
      this.conf = conf;
      this.clientCommon = new HttpClientCommon(conf.client);
      this.httpMetrics = new HttpMetrics(HttpStageLabel.ORIGIN, conf.pagination.mode);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      this.conf.basic.init(this.getContext(), com.streamsets.pipeline.lib.http.Groups.HTTP.name(), "conf.basic.", issues);
      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, com.streamsets.pipeline.lib.http.Groups.HTTP.name(), "conf.dataFormatConfig.", issues);
      this.conf.init((Source.Context)this.getContext(), com.streamsets.pipeline.lib.http.Groups.HTTP.name(), "conf.", issues);
      if (this.conf.client.tlsConfig.isEnabled()) {
         this.conf.client.tlsConfig.init(this.getContext(), com.streamsets.pipeline.lib.http.Groups.TLS.name(), "conf.tlsConfig.", issues);
      }

      this.resourceVars = ((Source.Context)this.getContext()).createELVars();
      this.resourceEval = ((Source.Context)this.getContext()).createELEval("resourceUrl");
      this.bodyVars = ((Source.Context)this.getContext()).createELVars();
      this.bodyEval = ((Source.Context)this.getContext()).createELEval("requestBody");
      Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.conf.timeZoneID)));
      TimeEL.setCalendarInContext(this.bodyVars, calendar);
      this.headerVars = ((Source.Context)this.getContext()).createELVars();
      this.headerEval = ((Source.Context)this.getContext()).createELEval("headers");
      this.stopVars = ((Source.Context)this.getContext()).createELVars();
      this.stopEval = ((Source.Context)this.getContext()).createELEval("stopCondition");
      this.next = null;
      this.haveMorePages = false;
      if (this.conf.responseStatusActionConfigs != null) {
         String cfgName = "conf.responseStatusActionConfigs";
         Iterator var4 = this.conf.responseStatusActionConfigs.iterator();

         while(var4.hasNext()) {
            HttpResponseActionConfigBean actionConfig = (HttpResponseActionConfigBean)var4.next();
            if (actionConfig.getAction() == ResponseAction.ERROR_RECORD) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.lib.http.Groups.HTTP.name(), "conf.responseStatusActionConfigs", Errors.HTTP_37, new Object[]{actionConfig.getAction().getLabel(), actionConfig.getStatusCode()}));
            }
         }

         HttpStageUtil.validateStatusActionConfigs(issues, this.getContext(), this.conf.responseStatusActionConfigs, this.statusToActionConfigs, "conf.responseStatusActionConfigs");
      }

      this.timeoutActionConfig = this.conf.responseTimeoutActionConfig;
      issues.addAll(HttpStageUtil.loadSecureProperties(this.getContext(), this.conf.secureHeaders, "secureHeaders"));
      if (issues.isEmpty()) {
         try {
            this.configureClient(issues);
         } catch (StageException var6) {
            ExceptionUtils.throwUndeclared(var6);
         }

         this.httpMetrics.init(this.getContext());
         this.publishLineageEvent();
      }

      return issues;
   }

   private void configureClient(List issues) throws StageException {
      this.clientCommon.init(issues, this.getContext());
      if (issues.isEmpty()) {
         this.client = this.clientCommon.getClient();
         this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
      }

   }

   private void reconnectClient() throws StageException {
      this.closeHttpResources();
      this.client = this.clientCommon.buildNewClient();
   }

   public void destroy() {
      this.closeHttpResources();
      this.clientBuilder = null;
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      super.destroy();
   }

   private void closeHttpResources() {
      if (this.response != null) {
         this.response.close();
         this.response = null;
      }

      if (this.client != null) {
         this.client.close();
         this.client = null;
      }

   }

   protected long timeNow() {
      return System.currentTimeMillis();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      long start = this.timeNow();
      int chunksToFetch = Math.min(this.conf.basic.maxBatchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.basic.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.HTTP_35, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      boolean firstPagination = true;
      Optional newSourceOffset = Optional.empty();
      this.recordCount = 0;
      this.setPageOffset(lastSourceOffset);
      this.setResolvedUrl(this.resolveInitialUrl(lastSourceOffset));
      WebTarget target = this.client.target(this.getResolvedUrl());
      if (this.requestContainsSensitiveInfo() && !target.getUri().getScheme().toLowerCase().startsWith("https")) {
         LOG.error(Errors.HTTP_07.getMessage());
         throw new StageException(Errors.HTTP_07, new Object[0]);
      } else {
         boolean uninterrupted = true;

         while(!this.waitTimeExpired(start) && uninterrupted && this.recordCount < chunksToFetch) {
            long startRecord = this.timeNow();
            if (this.parser != null) {
               newSourceOffset = Optional.of(this.parseResponse(start, startRecord, chunksToFetch, batchMaker));
            } else if (this.shouldMakeRequest()) {
               long startTime = this.timeNow();
               if (this.conf.pagination.mode != PaginationMode.NONE) {
                  target = this.client.target(this.resolveNextPageUrl((String)newSourceOffset.orElse(null)));
                  uninterrupted = ThreadUtil.sleep(this.conf.pagination.rateLimit);
               }

               this.makeRequest(target);
               if (this.lastRequestTimedOut) {
                  String actionName = this.conf.responseTimeoutActionConfig.getAction().name();
                  LOG.warn("HTTPClient timed out after waiting {} ms for response from server; reconnecting client and proceeding as per configured {} action", this.conf.client.readTimeoutMillis, actionName);
                  this.reconnectClient();
                  return this.nonTerminating(lastSourceOffset);
               }

               newSourceOffset = this.processResponse(start, startRecord, chunksToFetch, batchMaker);
               if (this.conf.pagination.mode != PaginationMode.NONE) {
                  this.httpMetrics.updateTimerPagination(firstPagination, this.timeNow() - startTime);
                  if (firstPagination) {
                     firstPagination = false;
                  }
               }
            } else {
               if (this.conf.httpMode == HttpClientMode.BATCH) {
                  return null;
               }

               uninterrupted = ThreadUtil.sleep(100L);
            }
         }

         return (String)newSourceOffset.orElse(lastSourceOffset);
      }
   }

   @VisibleForTesting
   String resolveInitialUrl(String storedOffset) throws ELEvalException {
      if (LINK_PAGINATION.contains(this.conf.pagination.mode) && StringUtils.isNotBlank(storedOffset)) {
         HttpSourceOffset offset = HttpSourceOffset.fromString(storedOffset);
         return offset.getUrl();
      } else {
         return (String)this.resourceEval.eval(this.resourceVars, this.conf.resourceUrl, String.class);
      }
   }

   @VisibleForTesting
   String resolveNextPageUrl(String sourceOffset) throws ELEvalException {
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
         if (StringUtils.isNotEmpty(sourceOffset)) {
            startAt = HttpSourceOffset.fromString(sourceOffset).getStartAt();
         }

         this.resourceVars.addVariable("startAt", startAt);
         this.bodyVars.addVariable("startAt", startAt);
      }
   }

   private boolean waitTimeExpired(long start) {
      boolean timeExpired = false;
      if (System.currentTimeMillis() - start > (long)this.conf.basic.maxWaitTime) {
         timeExpired = true;
         this.timeoutType = TimeoutType.REQUEST;
         LOG.warn(Errors.HTTP_18.getMessage(), TimeoutType.REQUEST.getReason());
      }

      return timeExpired;
   }

   private void makeRequest(WebTarget target) throws StageException {
      String reasonRetry = null;
      this.hasher = HF.newHasher();
      MultivaluedMap resolvedHeaders = this.resolveHeaders();
      Invocation.Builder invocationBuilder = target.request().property("jersey.config.client.oauth1.access.token", this.authToken).headers(resolvedHeaders);
      boolean keepRequesting = !((Source.Context)this.getContext()).isStopped();
      int consecutiveTokenRenewals = 0;
      long start = this.timeNow();

      while(keepRequesting) {
         long startPetition = this.timeNow();

         try {
            if (this.conf.requestBody != null && !this.conf.requestBody.isEmpty() && this.conf.httpMethod != HttpMethod.GET) {
               String requestBody = (String)this.bodyEval.eval(this.bodyVars, this.conf.requestBody, String.class);
               String contentType = HttpStageUtil.getContentTypeWithDefault(resolvedHeaders, this.conf.defaultRequestContentType);
               this.hasher.putString(requestBody, Charset.forName(this.conf.dataFormatConfig.charset));
               this.setResponse(invocationBuilder.method(this.conf.httpMethod.getLabel(), Entity.entity(requestBody, contentType)));
            } else {
               this.setResponse(invocationBuilder.method(this.conf.httpMethod.getLabel()));
            }

            long end = this.timeNow();
            this.httpMetrics.updateTimers(HttpMetricsLabels.REQUEST_TIMER, end - startPetition);
            LOG.debug("Retrieved response in {} ms", end - start);
            this.lastRequestTimedOut = false;
            int status = this.response.getStatus();
            this.httpMetrics.updateGauge(HttpMetricsLabels.STATUS_COUNTER, Integer.toString(this.response.getStatus()));
            boolean statusOk = status >= 200 && status < 300;
            if (!statusOk) {
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.STATUS.getLabel());
            }

            if (this.conf.client.useOAuth2 && (status == 403 || status == 401)) {
               ++consecutiveTokenRenewals;
               HttpStageUtil.assertConsecutiveOAuth2TokenRenewalLimit(consecutiveTokenRenewals);
               HttpStageUtil.getNewOAuth2Token(this.conf.client.oauth2, this.client);
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.TOKEN.getLabel());
               reasonRetry = HttpErrorLabels.TOKEN.getRetriesLabel();
            } else if (!statusOk && this.statusToActionConfigs.containsKey(status)) {
               consecutiveTokenRenewals = 0;
               reasonRetry = HttpErrorLabels.STATUS.getRetriesLabel();
               HttpResponseActionConfigBean actionConf = (HttpResponseActionConfigBean)this.statusToActionConfigs.get(status);
               boolean statusChanged = this.lastStatus != status || this.lastRequestTimedOut;
               final AtomicInteger retryCountObj = new AtomicInteger(this.retryCount);
               final AtomicLong backoffExp = new AtomicLong(this.backoffIntervalExponential);
               final AtomicLong backoffLin = new AtomicLong(this.backoffIntervalLinear);
               HttpStageUtil.applyResponseAction(actionConf, statusChanged, (input) -> {
                  return new StageException(Errors.HTTP_14, new Object[]{status, this.response.readEntity(String.class)});
               }, retryCountObj, backoffLin, backoffExp);
               this.retryCount = retryCountObj.get();
               this.backoffIntervalExponential = backoffExp.get();
               this.backoffIntervalLinear = backoffLin.get();
            } else {
               consecutiveTokenRenewals = 0;
               keepRequesting = false;
               this.retryCount = 0;
               this.httpMetrics.updateTimers(HttpMetricsLabels.SUCCESSFUL_REQUEST_TIMER, this.timeNow() - start);
            }

            this.lastStatus = status;
         } catch (Exception var20) {
            LOG.debug("Request failed after {} ms", System.currentTimeMillis() - start);
            Throwable cause = var20.getCause();
            if (!(cause instanceof TimeoutException) && !(cause instanceof SocketTimeoutException)) {
               if (!(cause instanceof InterruptedException)) {
                  LOG.error(String.format("ProcessingException attempting to make request in HttpClientSource: %s", var20.getMessage()), var20);
                  this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.UNSPECIFIC.getLabel());
                  Throwable reportEx = cause != null ? cause : var20;
                  StageException stageException = new StageException(Errors.HTTP_32, new Object[]{this.getResponseStatus(), ((Throwable)reportEx).toString(), reportEx});
                  LOG.error(stageException.getMessage());
                  throw stageException;
               }

               LOG.error(String.format("InterruptedException attempting to make request in HttpClientSource; stopping: %s", var20.getMessage()), var20);
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, HttpErrorLabels.UNSPECIFIC.getLabel());
               keepRequesting = false;
            } else {
               if (this.timeoutType == null) {
                  this.timeoutType = HttpStageUtil.findTimeoutType(var20);
               }

               String timeoutMessage = this.timeoutType == TimeoutType.UNKNOWN ? var20.getMessage() : this.timeoutType.getMessage();
               LOG.warn("{} attempting to read response in HttpClientSource: {}", new Object[]{cause.getClass().getSimpleName(), timeoutMessage, var20});
               this.httpMetrics.updateGauge(HttpMetricsLabels.ERROR_COUNTER, this.timeoutType.getMetricsMessage());
               if (this.timeoutActionConfig != null) {
                  HttpResponseActionConfigBean actionConf = this.timeoutActionConfig;
                  boolean firstTimeout = !this.lastRequestTimedOut;
                  final AtomicInteger retryCountObj = new AtomicInteger(this.retryCount);
                  final AtomicLong backoffExp = new AtomicLong(this.backoffIntervalExponential);
                  final AtomicLong backoffLin = new AtomicLong(this.backoffIntervalLinear);
                  HttpStageUtil.applyResponseAction(actionConf, firstTimeout, (input) -> {
                     return new StageException(Errors.HTTP_18, new Object[]{timeoutMessage});
                  }, retryCountObj, backoffLin, backoffExp);
                  this.retryCount = retryCountObj.get();
                  this.backoffIntervalExponential = backoffExp.get();
                  this.backoffIntervalLinear = backoffLin.get();
               }

               reasonRetry = HttpErrorLabels.TIMEOUT.getRetriesLabel();
               this.lastRequestTimedOut = true;
               keepRequesting = false;
            }
         }

         keepRequesting &= !this.getContext().isStopped();
         if (reasonRetry != null) {
            this.httpMetrics.updateGauge(HttpMetricsLabels.RETRIES_COUNTER, reasonRetry);
         }
      }

      this.currentParameterHash = this.hasher.hash().toString();
   }

   private boolean shouldMakeRequest() {
      long now = this.timeNow();
      boolean shouldMakeRequest = this.lastRequestCompletedTime == -1L;
      shouldMakeRequest |= this.lastRequestTimedOut;
      shouldMakeRequest |= this.next != null;
      shouldMakeRequest |= this.haveMorePages && this.conf.pagination.mode != PaginationMode.LINK_HEADER;
      shouldMakeRequest |= now > this.lastRequestCompletedTime + this.conf.pollingInterval && this.conf.httpMode == HttpClientMode.POLLING;
      shouldMakeRequest |= now > this.lastRequestCompletedTime && this.conf.httpMode == HttpClientMode.STREAMING && this.conf.httpMethod != HttpMethod.HEAD;
      shouldMakeRequest &= !this.endOfTheBatch;
      return shouldMakeRequest;
   }

   @VisibleForTesting
   String parseResponse(long start, long startRecord, int maxRecords, BatchMaker batchMaker) throws StageException {
      HttpSourceOffset sourceOffset = new HttpSourceOffset(this.getResolvedUrl(), this.currentParameterHash, this.timeNow(), this.getCurrentPage());
      InputStream in = null;
      if (this.parser == null) {
         in = (InputStream)this.getResponse().readEntity(InputStream.class);

         try {
            this.parser = this.parserFactory.getParser(sourceOffset.toString(), in, "0");
         } catch (DataParserException var23) {
            if (var23.getErrorCode() == com.streamsets.pipeline.lib.parser.json.Errors.JSON_PARSER_00) {
               LOG.warn("No data returned in HTTP response body.", var23);
               return sourceOffset.toString();
            }

            LOG.warn("Error parsing response", var23);
            throw var23;
         }
      }

      Record record = null;
      int subRecordCount = 0;

      try {
         do {
            record = this.parser.parse();
            if (record == null) {
               break;
            }

            record.getHeader().setAttribute("HTTP-Status", String.format("%d", this.getResponse().getStatus()));
            if (this.conf.pagination.mode == PaginationMode.LINK_FIELD) {
               RecordEL.setRecordInContext(this.stopVars, record);
               this.haveMorePages = !(Boolean)this.stopEval.eval(this.stopVars, this.conf.pagination.stopCondition, Boolean.class);
               if (this.haveMorePages) {
                  String nextPageURLPrefix = StringUtils.isNotBlank(this.conf.pagination.nextPageURLPrefix) ? this.conf.pagination.nextPageURLPrefix : "";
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

            if (this.conf.pagination.mode != PaginationMode.NONE) {
               if (!record.has(this.conf.pagination.resultFieldPath)) {
                  LOG.debug("HTTP-Status: {}. Record does not contain result field path '{}'", this.getResponseStatus(), this.conf.pagination.resultFieldPath);
               }

               subRecordCount = this.parsePaginatedResult(batchMaker, sourceOffset.toString(), record);
               this.recordCount += subRecordCount;
            } else {
               this.addResponseHeaders(record.getHeader());
               batchMaker.addRecord(record, new String[0]);
               ++this.recordCount;
            }
         } while(this.recordCount < maxRecords && !this.waitTimeExpired(start));
      } catch (IOException var24) {
         LOG.error(Errors.HTTP_00.getMessage(), new Object[]{this.getResponseStatus(), var24.toString(), var24});
         this.errorRecordHandler.onError(Errors.HTTP_00, new Object[]{this.getResponseStatus(), var24.toString(), var24});
      } finally {
         try {
            if (record == null) {
               this.cleanupResponse(in);
            }

            if (subRecordCount != 0) {
               this.incrementSourceOffset(sourceOffset, subRecordCount);
            }
         } catch (IOException var22) {
            LOG.warn(Errors.HTTP_28.getMessage(), new Object[]{this.getResponseStatus(), var22.toString(), var22});
            this.errorRecordHandler.onError(Errors.HTTP_28, new Object[]{this.getResponseStatus(), var22.toString(), var22});
         }

      }

      this.httpMetrics.updateTimers(HttpMetricsLabels.RECORD_TIMER, this.timeNow() - startRecord);
      return sourceOffset.toString();
   }

   @VisibleForTesting
   Response getResponse() {
      return this.response;
   }

   String getResponseStatus() {
      return this.getResponse() == null ? "NULL" : String.format("%d", this.getResponse().getStatus());
   }

   @VisibleForTesting
   void setResponse(Response response) {
      this.response = response;
   }

   String parseHeadersOnly(BatchMaker batchMaker) throws StageException {
      HttpSourceOffset sourceOffset = new HttpSourceOffset(this.getResolvedUrl(), this.currentParameterHash, System.currentTimeMillis(), this.getCurrentPage());
      Record record = ((Source.Context)this.getContext()).createRecord(sourceOffset + "::0");
      this.addResponseHeaders(record.getHeader());
      record.set(Field.create(new HashMap()));
      batchMaker.addRecord(record, new String[0]);
      ++this.recordCount;
      this.incrementSourceOffset(sourceOffset, 1);
      this.lastRequestCompletedTime = System.currentTimeMillis();
      return sourceOffset.toString();
   }

   private void incrementSourceOffset(HttpSourceOffset sourceOffset, int increment) {
      if (this.conf.pagination.mode == PaginationMode.BY_PAGE) {
         sourceOffset.incrementStartAt(1);
      } else if (this.conf.pagination.mode == PaginationMode.BY_OFFSET) {
         sourceOffset.incrementStartAt(increment);
      }

   }

   private void cleanupResponse(InputStream in) throws IOException {
      IOException ex = null;
      LOG.debug("Cleanup after request processing complete.");
      this.lastRequestCompletedTime = System.currentTimeMillis();
      if (in != null) {
         try {
            in.close();
         } catch (IOException var5) {
            LOG.warn("Error closing input stream", ex);
            ex = var5;
         }
      }

      this.getResponse().close();
      this.setResponse(null);

      try {
         this.parser.close();
      } catch (IOException var4) {
         LOG.warn("Error closing parser", ex);
         ex = var4;
      }

      this.parser = null;
      if (ex != null) {
         throw ex;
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

   private int parsePaginatedResult(BatchMaker batchMaker, String sourceOffset, Record record) throws StageException {
      int numSubRecords = 0;
      Field resultField;
      StageException stageException;
      if (!record.has(this.conf.pagination.resultFieldPath)) {
         if (!this.haveMorePages) {
            stageException = new StageException(Errors.HTTP_12, new Object[]{this.getResponseStatus(), this.conf.pagination.resultFieldPath});
            LOG.error(stageException.getMessage());
            throw stageException;
         }

         resultField = Field.create(new LinkedList());
      } else {
         resultField = record.get(this.conf.pagination.resultFieldPath);
      }

      if (resultField.getType() != Type.LIST) {
         stageException = new StageException(Errors.HTTP_08, new Object[]{this.getResponseStatus(), resultField.getType()});
         LOG.error(stageException.getMessage());
         throw stageException;
      } else {
         List results = resultField.getValueAsList();
         int subRecordIdx = 0;

         for(Iterator var8 = results.iterator(); var8.hasNext(); ++numSubRecords) {
            Field result = (Field)var8.next();
            Record r = ((Source.Context)this.getContext()).createRecord(sourceOffset + "::" + subRecordIdx++);
            if (this.conf.pagination.keepAllFields) {
               r.set(record.get().clone());
               r.set(this.conf.pagination.resultFieldPath, result);
            } else {
               r.set(result);
            }

            this.addResponseHeaders(r.getHeader());
            batchMaker.addRecord(r, new String[0]);
         }

         if (this.conf.pagination.mode != PaginationMode.LINK_FIELD) {
            this.haveMorePages = numSubRecords > 0;
         }

         return numSubRecords;
      }
   }

   private void addResponseHeaders(Record.Header header) {
      MultivaluedMap headers = this.getResponse().getStringHeaders();
      if (headers != null) {
         Iterator var3 = headers.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry entry = (Map.Entry)var3.next();
            if (!((List)entry.getValue()).isEmpty()) {
               String firstValue = (String)((List)entry.getValue()).get(0);
               header.setAttribute((String)entry.getKey(), firstValue);
            }
         }

      }
   }

   private boolean requestContainsSensitiveInfo() {
      boolean sensitive = false;
      Iterator var2 = this.conf.headers.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry header = (Map.Entry)var2.next();
         if (((String)header.getKey()).contains("vault:") || ((String)header.getValue()).contains("vault:")) {
            sensitive = true;
            break;
         }
      }

      if (this.conf.requestBody != null && this.conf.requestBody.contains("vault:")) {
         sensitive = true;
      }

      return sensitive;
   }

   private MultivaluedMap resolveHeaders() throws StageException {
      MultivaluedMap requestHeaders = new MultivaluedHashMap();
      Iterator var2 = this.conf.headers.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         List header = new ArrayList(1);
         Object resolvedValue = this.headerEval.eval(this.headerVars, (String)entry.getValue(), String.class);
         header.add(resolvedValue);
         requestHeaders.put((String)entry.getKey(), header);
         this.hasher.putString((CharSequence)entry.getKey(), Charset.forName(this.conf.dataFormatConfig.charset));
         this.hasher.putString((CharSequence)entry.getValue(), Charset.forName(this.conf.dataFormatConfig.charset));
      }

      var2 = this.conf.secureHeaders.iterator();

      while(var2.hasNext()) {
         SecurePropertyConfig securePropertyConfig = (SecurePropertyConfig)var2.next();
         if (!Strings.isNullOrEmpty(securePropertyConfig.key)) {
            requestHeaders.put(securePropertyConfig.key, Arrays.asList(securePropertyConfig.value.get()));
         }
      }

      return requestHeaders;
   }

   private Optional processResponse(long start, long startRecord, int maxRecords, BatchMaker batchMaker) throws StageException {
      Optional newSourceOffset = Optional.empty();
      if (this.getResponse() == null) {
         return newSourceOffset;
      } else {
         int status = this.getResponse().getStatus();
         if (status >= 200 && status < 300) {
            if (this.conf.pagination.mode == PaginationMode.LINK_HEADER) {
               this.next = this.getResponse().getLink("next");
               if (this.next == null) {
                  this.haveMorePages = false;
               }
            }

            if (this.getResponse().hasEntity()) {
               newSourceOffset = Optional.of(this.parseResponse(start, startRecord, maxRecords, batchMaker));
            } else if (this.conf.httpMethod.getLabel() == "HEAD") {
               newSourceOffset = Optional.of(this.parseHeadersOnly(batchMaker));
            } else if (this.conf.httpMode == HttpClientMode.BATCH) {
               this.endOfTheBatch = true;
            }

            return newSourceOffset;
         } else {
            this.lastRequestCompletedTime = System.currentTimeMillis();
            String reason;
            String respString;
            if (this.timeoutType == null) {
               reason = this.getResponse().getStatusInfo().getReasonPhrase();
               respString = (String)this.getResponse().readEntity(String.class);
            } else {
               reason = Errors.HTTP_18.getMessage();
               respString = this.timeoutType.getReason();
            }

            String errorMsg = reason + " : " + respString;
            LOG.warn(Errors.HTTP_01.getMessage(), status, errorMsg);
            if (this.conf.propagateAllHttpResponses) {
               Map mapFields = new HashMap();
               mapFields.put(this.conf.errorResponseField, Field.create(respString));
               Record r = ((Source.Context)this.getContext()).createRecord("");
               r.set(Field.create(mapFields));
               this.addResponseHeaders(r.getHeader());
               r.getHeader().setAttribute("HTTP-Status", String.format("%d", this.getResponse().getStatus()));
               batchMaker.addRecord(r, new String[0]);
            } else {
               this.errorRecordHandler.onError(Errors.HTTP_01, new Object[]{status, errorMsg});
            }

            this.getResponse().close();
            this.setResponse(null);
            return newSourceOffset;
         }
      }
   }

   protected String nonTerminating(String sourceOffset) {
      return sourceOffset == null ? "" : sourceOffset;
   }

   @VisibleForTesting
   String getResolvedUrl() {
      return this.resolvedUrl;
   }

   @VisibleForTesting
   void setResolvedUrl(String resolvedUrl) {
      this.resolvedUrl = resolvedUrl;
   }

   void publishLineageEvent() {
      LineageEvent event = ((Source.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.HTTP.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, ((Source.Context)this.getContext()).getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.conf.resourceUrl);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), "HTTP");
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), LineageEventValueType.NONE.getLabel());
      event.setProperties(props);
      ((Source.Context)this.getContext()).publishLineageEvent(event);
   }

   static {
      LINK_PAGINATION = ImmutableSet.of(PaginationMode.LINK_HEADER, PaginationMode.LINK_FIELD);
      HF = Hashing.sha256();
   }
}
