package com.streamsets.pipeline.stage.processor.controlHub;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.lib.config.UserAuthInjectionFilter;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.orchestrator.connection.AuthenticationType;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.parser.DataParserFormat;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.connection.OrchestratorConnectionUtils;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.ws.rs.client.AsyncInvoker;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.MultivaluedHashMap;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ControlHubApiProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(ControlHubApiProcessor.class);
   private static final String REQUEST_BODY_CONFIG_NAME = "requestBody";
   private static final String X_SS_REST_CALL = "X-SS-REST-CALL";
   private static final String X_REQUESTED_BY = "X-Requested-By";
   private static final String HEADER_CONFIG_NAME = "headers";
   private static final String HTTP_METHOD_CONFIG_NAME = "httpMethod";
   private ControlHubApiConfig conf;
   private DataParserFactory parserFactory;
   private ErrorRecordHandler errorRecordHandler;
   private ELVars bodyVars;
   private ELEval bodyEval;
   private ELVars headerVars;
   private ELEval headerEval;
   private ELVars methodVars;
   private ELEval methodEval;
   private Cache cachedUserAuthKeys;
   private Client client;
   private final Map resolvedRecords = new LinkedHashMap();

   ControlHubApiProcessor(ControlHubApiConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.conf.controlHubConfig.init(this.getContext(), issues, false);
      boolean useApiUserCredentials = this.conf.controlHubConfig.connection.authenticationType == AuthenticationType.API_USER_CREDENTIALS;
      if (useApiUserCredentials && ControlHubURLChecker.baseUrlContainsElsInUnsupportedPosition(this.conf.controlHubConfig.connection.baseUrl)) {
         LOG.error("The base URL can not contain ELs when using API_USER_CREDENTIALS");
         issues.add(((Processor.Context)this.getContext()).createConfigIssue("Control HUB API", "conf.controlHubConfig.baseUrl", ControlHubApiErrors.CONTROL_HUB_API_03, new Object[0]));
      }

      if (!useApiUserCredentials) {
         this.cachedUserAuthKeys = CacheBuilder.newBuilder().maximumSize(1000L).expireAfterAccess(15L, TimeUnit.MINUTES).build();
      }

      this.client = this.conf.controlHubConfig.getClientBuilder().build();
      this.bodyVars = ((Processor.Context)this.getContext()).createELVars();
      this.bodyEval = ((Processor.Context)this.getContext()).createELEval("requestBody");
      this.headerVars = ((Processor.Context)this.getContext()).createELVars();
      this.headerEval = ((Processor.Context)this.getContext()).createELEval("headers");
      this.methodVars = ((Processor.Context)this.getContext()).createELVars();
      this.methodEval = ((Processor.Context)this.getContext()).createELEval("httpMethod");
      DataParserFactoryBuilder builder = new DataParserFactoryBuilder(this.getContext(), DataParserFormat.JSON);
      ((DataParserFactoryBuilder)builder.setMaxDataLen(-1)).setMode(JsonMode.MULTIPLE_OBJECTS);

      try {
         this.parserFactory = builder.build();
      } catch (Exception var5) {
         LOG.error("Can't create parserFactory", var5);
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_06, new Object[]{var5.toString(), var5}));
      }

      return issues;
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      super.destroy();
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      this.resolvedRecords.clear();
      List futureResponses = new ArrayList();
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         try {
            futureResponses.add(this.controlHubApiAsyncRequest((Record)records.next()));
         } catch (OnRecordErrorException var6) {
            this.errorRecordHandler.onError(var6);
         }
      }

      this.getAsyncResponses(futureResponses, batch, batchMaker);
   }

   private Future controlHubApiAsyncRequest(Record record) throws OnRecordErrorException {
      String resolvedUrl = this.conf.controlHubConfig.getResolvedUrl(record);
      LOG.debug("Resolved HTTP Client URL: '{}'", resolvedUrl);

      String baseResolvedUrl;
      try {
         baseResolvedUrl = OrchestratorConnectionUtils.getResolvedBaseUrl(resolvedUrl);
      } catch (MalformedURLException var11) {
         throw new OnRecordErrorException(record, ControlHubApiErrors.CONTROL_HUB_API_01, new Object[]{resolvedUrl, var11});
      }

      WebTarget target = this.client.target(resolvedUrl);
      if (this.conf.controlHubConfig.connection.authenticationType == AuthenticationType.USER_PASSWORD) {
         target.register(new UserAuthInjectionFilter(() -> {
            return this.getUserAuthToken(baseResolvedUrl);
         }));
      }

      MultivaluedMap resolvedHeaders = this.resolveHeaders(this.conf.headers, record);
      AsyncInvoker asyncInvoker = target.request().headers(resolvedHeaders).header("X-SS-REST-CALL", "true").header("X-Requested-By", "Control Hub API Processor").async();
      HttpMethod method = this.getHttpMethod(this.conf.httpMethod, this.conf.methodExpression, record);
      Future futureResponse;
      if (this.conf.requestBody != null && !this.conf.requestBody.isEmpty() && method != HttpMethod.GET) {
         RecordEL.setRecordInContext(this.bodyVars, record);
         String requestBody = (String)this.bodyEval.eval(this.bodyVars, this.conf.requestBody, String.class);
         String contentType = "application/json";
         this.resolvedRecords.put(record, new HeadersAndBody(resolvedHeaders, requestBody, contentType, method, target));
         futureResponse = asyncInvoker.method(method.getLabel(), Entity.entity(requestBody, contentType));
      } else {
         this.resolvedRecords.put(record, new HeadersAndBody(resolvedHeaders, null, null, method, target));
         futureResponse = asyncInvoker.method(method.getLabel());
      }

      return futureResponse;
   }

   private void getAsyncResponses(List responses, Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) {
      Iterator records = batch.getRecords();
      int recordNum = 0;

      while(records.hasNext()) {
         try {
            Record currentRecord = this.processResponse((Record)records.next(), (Future)responses.get(recordNum), this.conf.maxRequestCompletionSecs);
            if (currentRecord != null) {
               batchMaker.addRecord(currentRecord);
            }
         } catch (OnRecordErrorException var12) {
            this.errorRecordHandler.onError(var12);
         } catch (SchApiUnauthorizedException var13) {
            this.renewToken(var13.getRecord());
            Record currentRecord = this.processResponse(var13.getRecord(), this.controlHubApiAsyncRequest(var13.getRecord()), var13.getMaxRequestCompletionSecs());
            if (currentRecord != null) {
               batchMaker.addRecord(currentRecord);
            }
         } finally {
            ++recordNum;
         }
      }

      if (!this.resolvedRecords.isEmpty()) {
         this.reprocessIfRequired(batchMaker);
      }

   }

   private void reprocessIfRequired(SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Map responses = new HashMap(this.resolvedRecords.size());

      Iterator var3;
      Map.Entry entry;
      Future responseFuture;
      for(var3 = this.resolvedRecords.entrySet().iterator(); var3.hasNext(); responses.put((Record)entry.getKey(), responseFuture)) {
         entry = (Map.Entry)var3.next();
         HeadersAndBody hb = (HeadersAndBody)entry.getValue();
         AsyncInvoker asyncInvoker = hb.target.request().headers(hb.resolvedHeaders).async();
         if (hb.requestBody != null) {
            responseFuture = asyncInvoker.method(hb.method.getLabel(), Entity.entity(hb.requestBody, hb.contentType));
         } else {
            responseFuture = asyncInvoker.method(hb.method.getLabel());
         }
      }

      var3 = responses.entrySet().iterator();

      while(var3.hasNext()) {
         entry = (Map.Entry)var3.next();

         try {
            Record output = this.processResponse((Record)entry.getKey(), (Future)entry.getValue(), this.conf.maxRequestCompletionSecs);
            if (output != null) {
               batchMaker.addRecord(output);
            }
         } catch (OnRecordErrorException var8) {
            this.errorRecordHandler.onError(var8);
         }
      }

   }

   private Record processResponse(Record record, Future responseFuture, long maxRequestCompletionSecs) throws StageException {
      try {
         Response response = (Response)responseFuture.get(maxRequestCompletionSecs, TimeUnit.SECONDS);

         Record var9;
         try {
            InputStream responseBody = null;
            if (response.hasEntity()) {
               responseBody = (InputStream)response.readEntity(InputStream.class);
            }

            int responseStatus = response.getStatus();
            if (responseStatus == 401) {
               throw new SchApiUnauthorizedException(Errors.HTTP_01, record, maxRequestCompletionSecs);
            }

            if (responseStatus < 200 || responseStatus >= 300) {
               this.resolvedRecords.remove(record);
               throw new OnRecordErrorException(record, Errors.HTTP_01, new Object[]{response.getStatus(), response.getStatusInfo().getReasonPhrase() + " " + responseBody});
            }

            this.resolvedRecords.remove(record);
            Record parsedResponse = this.parseResponse(responseBody);
            if (parsedResponse != null) {
               record.set(this.conf.outputField, parsedResponse.get());
            } else if (responseBody == null && responseStatus != 204) {
               record.set(this.conf.outputField, Field.create(Type.STRING, null));
            }

            var9 = record;
         } catch (Throwable var11) {
            if (response != null) {
               try {
                  response.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (response != null) {
            response.close();
         }

         return var9;
      } catch (ExecutionException | InterruptedException var12) {
         LOG.error(Errors.HTTP_03.getMessage(), var12.toString(), var12);
         throw new OnRecordErrorException(record, Errors.HTTP_03, new Object[]{var12.toString()});
      } catch (TimeoutException var13) {
         LOG.error("HTTP request future timed out: {}", var13.toString(), var13);
         throw new OnRecordErrorException(record, Errors.HTTP_03, new Object[]{var13.toString()});
      }
   }

   private Record parseResponse(InputStream response) throws StageException {
      Record record = null;
      if (response != null) {
         try {
            DataParser parser = this.parserFactory.getParser("", response, "0");

            try {
               record = parser.parse();
            } catch (Throwable var7) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (DataParserException | IOException var8) {
            this.errorRecordHandler.onError(Errors.HTTP_00, new Object[]{var8.toString(), var8});
         }
      }

      return record;
   }

   private MultivaluedMap resolveHeaders(Map headers, Record record) throws StageException {
      RecordEL.setRecordInContext(this.headerVars, record);
      MultivaluedMap requestHeaders = new MultivaluedHashMap();
      Iterator var4 = headers.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         List header = new ArrayList(1);
         Object resolvedValue = this.headerEval.eval(this.headerVars, (String)entry.getValue(), String.class);
         header.add(resolvedValue);
         requestHeaders.put((String)entry.getKey(), header);
      }

      return requestHeaders;
   }

   private HttpMethod getHttpMethod(HttpMethod httpMethod, String methodExpression, Record record) throws ELEvalException {
      if (httpMethod != HttpMethod.EXPRESSION) {
         return httpMethod;
      } else {
         RecordEL.setRecordInContext(this.methodVars, record);
         return HttpMethod.valueOf((String)this.methodEval.eval(this.methodVars, methodExpression, String.class));
      }
   }

   private void renewToken(Record record) {
      String resolvedUrl = this.conf.controlHubConfig.getResolvedUrl(record);

      String baseUrl;
      try {
         baseUrl = OrchestratorConnectionUtils.getResolvedBaseUrl(resolvedUrl);
      } catch (MalformedURLException var5) {
         throw new OnRecordErrorException(record, ControlHubApiErrors.CONTROL_HUB_API_01, new Object[]{resolvedUrl, var5});
      }

      if (this.conf.controlHubConfig.connection.authenticationType == AuthenticationType.USER_PASSWORD) {
         this.cachedUserAuthKeys.put(baseUrl, this.conf.controlHubConfig.getUserAuthToken(baseUrl));
      }

   }

   private String getUserAuthToken(String baseUrl) {
      try {
         return (String)this.cachedUserAuthKeys.get(baseUrl, () -> {
            return this.conf.controlHubConfig.getUserAuthToken(baseUrl);
         });
      } catch (ExecutionException | UncheckedExecutionException var3) {
         return null;
      }
   }

   private static class HeadersAndBody {
      final MultivaluedMap resolvedHeaders;
      final String requestBody;
      final String contentType;
      final HttpMethod method;
      final WebTarget target;

      HeadersAndBody(MultivaluedMap headers, String requestBody, String contentType, HttpMethod method, WebTarget target) {
         this.resolvedHeaders = headers;
         this.requestBody = requestBody;
         this.contentType = contentType;
         this.method = method;
         this.target = target;
      }
   }
}
