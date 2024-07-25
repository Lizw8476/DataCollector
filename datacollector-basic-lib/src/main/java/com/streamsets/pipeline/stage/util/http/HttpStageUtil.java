package com.streamsets.pipeline.stage.util.http;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.http.AuthenticationFailureException;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.Groups;
import com.streamsets.pipeline.lib.http.oauth2.OAuth2ConfigBean;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.origin.http.HttpResponseActionConfigBean;
import com.streamsets.pipeline.stage.origin.http.ResponseAction;
import java.io.IOException;
import java.net.ConnectException;
import java.net.MalformedURLException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.client.Client;
import javax.ws.rs.core.MultivaluedMap;
import org.apache.commons.httpclient.URIException;
import org.apache.commons.httpclient.util.URIUtil;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class HttpStageUtil {
   private static final Logger LOG = LoggerFactory.getLogger(HttpStageUtil.class);
   public static final String CONTENT_TYPE_HEADER = "Content-Type";
   public static final String DEFAULT_CONTENT_TYPE = "application/json";
   public static final int MAX_OAUTH2_CONSECUTIVE_TOKEN_RENEWALS = 1;

   HttpStageUtil() {
   }

   public static Object getFirstHeaderIgnoreCase(String name, MultivaluedMap headers) {
      Iterator var2 = headers.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry headerEntry = (Map.Entry)var2.next();
         if (name.equalsIgnoreCase((String)headerEntry.getKey())) {
            if (headerEntry.getValue() != null && !((List)headerEntry.getValue()).isEmpty()) {
               return ((List)headerEntry.getValue()).get(0);
            }
            break;
         }
      }

      return null;
   }

   public static String getContentTypeWithDefault(MultivaluedMap headers, String defaultType) {
      Object contentTypeObj = getFirstHeaderIgnoreCase("Content-Type", headers);
      return contentTypeObj != null ? contentTypeObj.toString() : defaultType;
   }

   public static void getNewOAuth2Token(OAuth2ConfigBean oauth2, Client client) throws StageException {
      LOG.info("OAuth2 Authentication token has likely expired. Fetching new token.");

      try {
         oauth2.reInit(client);
      } catch (AuthenticationFailureException var3) {
         LOG.error("OAuth2 Authentication failed", var3);
         throw new StageException(Errors.HTTP_21, new Object[0]);
      } catch (IOException var4) {
         LOG.error("OAuth2 Authentication Response does not contain access token", var4);
         throw new StageException(Errors.HTTP_22, new Object[0]);
      }
   }

   public static void assertConsecutiveOAuth2TokenRenewalLimit(int consecutiveTokenRenewals) throws StageException {
      if (consecutiveTokenRenewals > 1) {
         LOG.error(Errors.HTTP_38.getMessage(), consecutiveTokenRenewals);
         throw new StageException(Errors.HTTP_38, new Object[]{consecutiveTokenRenewals});
      }
   }

   public static String getContentType(DataFormat dataFormat) {
      switch (dataFormat) {
         case TEXT:
            return "text/plain";
         case JSON:
         case SDC_JSON:
            return "application/json";
         default:
            return "application/octet-stream";
      }
   }

   public static Record createEnvelopeRecord(PushSource.Context context, DataParserFactory parserFactory, List successRecords, List errorRecords, int statusCode, String errorMessage, DataFormat dataFormat) {
      Record envelopeRecord = context.createRecord("envelopeRecord");
      LinkedHashMap envelopeRecordVal = new LinkedHashMap();
      envelopeRecordVal.put("httpStatusCode", Field.create(statusCode));
      if (errorMessage != null) {
         envelopeRecordVal.put("errorMessage", Field.create(errorMessage));
      }

      envelopeRecordVal.put("data", Field.create(convertRecordsToFields(parserFactory, successRecords)));
      envelopeRecordVal.put("error", Field.create(convertRecordsToFields(parserFactory, errorRecords)));
      if (dataFormat.equals(DataFormat.XML)) {
         envelopeRecord.set(Field.create(ImmutableMap.of("response", Field.createListMap(envelopeRecordVal))));
      } else {
         envelopeRecord.set(Field.createListMap(envelopeRecordVal));
      }

      return envelopeRecord;
   }

   private static List convertRecordsToFields(DataParserFactory parserFactory, List<Record> recordList) {
      List<Field> fieldList = new ArrayList();
      recordList.forEach((record) -> {
         String rawDataHeader = record.getHeader().getAttribute("rawPayloadRecord");
         if (StringUtils.isNotEmpty(rawDataHeader)) {
            String rawData = record.get().getValueAsString();

            try {
               DataParser parser = parserFactory.getParser("rawData", rawData);

               try {
                  for(Record parsedRecord = parser.parse(); parsedRecord != null; parsedRecord = parser.parse()) {
                     fieldList.add(parsedRecord.get());
                  }
               } catch (Throwable var9) {
                  if (parser != null) {
                     try {
                        parser.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (parser != null) {
                  parser.close();
               }
            } catch (Exception var10) {
               fieldList.add(record.get());
               LOG.debug("Failed to parse rawPayloadRecord from Response sink", var10);
            }
         } else {
            fieldList.add(record.get());
         }

      });
      return fieldList;
   }

   public static List validateStatusActionConfigs(List issues, Stage.Context context, List responseStatusActionConfigs, Map statusToActionConfigs, String configName) {
      if (responseStatusActionConfigs != null) {
         String cfgName = configName;
         EnumSet backoffRetries = EnumSet.of(ResponseAction.RETRY_EXPONENTIAL_BACKOFF, ResponseAction.RETRY_LINEAR_BACKOFF);
         Iterator var7 = responseStatusActionConfigs.iterator();

         while(var7.hasNext()) {
            HttpResponseActionConfigBean actionConfig = (HttpResponseActionConfigBean)var7.next();
            HttpResponseActionConfigBean prevAction = (HttpResponseActionConfigBean)statusToActionConfigs.put(actionConfig.getStatusCode(), actionConfig);
            if (prevAction != null) {
               issues.add(context.createConfigIssue(Groups.HTTP.name(), cfgName, Errors.HTTP_17, new Object[]{actionConfig.getStatusCode()}));
            }

            if (backoffRetries.contains(actionConfig.getAction()) && actionConfig.getBackoffInterval() <= 0L) {
               issues.add(context.createConfigIssue(Groups.HTTP.name(), cfgName, Errors.HTTP_15, new Object[0]));
            }

            if (actionConfig.getStatusCode() >= 200 && actionConfig.getStatusCode() < 300) {
               issues.add(context.createConfigIssue(Groups.HTTP.name(), cfgName, Errors.HTTP_16, new Object[0]));
            }
         }
      }

      return issues;
   }

   public static List loadSecureProperties(Stage.Context context, List secureHeaders, String configName) {
      List issues = new ArrayList();
      Iterator var4 = secureHeaders.iterator();

      while(var4.hasNext()) {
         SecurePropertyConfig securePropertyConfig = (SecurePropertyConfig)var4.next();
         if (StringUtils.isNotEmpty(securePropertyConfig.key)) {
            try {
               securePropertyConfig.value.get();
            } catch (StageException var7) {
               issues.add(context.createConfigIssue(Groups.HTTP.name(), configName, Errors.HTTP_201, new Object[]{securePropertyConfig.key, var7.getErrorCode(), var7.getMessage()}));
            }
         }
      }

      return issues;
   }

   public static PassthroughAttributes applyResponseAction(HttpResponseActionConfigBean actionConf, boolean firstOccurence, Function createConfiguredErrorFunction, AtomicInteger retryCount, AtomicLong backoffIntervalLinear, AtomicLong backoffIntervalExponential) {
      return applyResponseAction(actionConf, firstOccurence, createConfiguredErrorFunction, retryCount, backoffIntervalLinear, backoffIntervalExponential, null, null, false, null);
   }

   public static PassthroughAttributes applyResponseAction(HttpResponseActionConfigBean actionConf, boolean firstOccurrence, Function createConfiguredErrorFunction, AtomicInteger retryCount, AtomicLong backoffIntervalLinear, AtomicLong backoffIntervalExponential, Record inputRecord, String errorRecordMessage, boolean forTimeout, TimeoutType timeoutType) {
      if (firstOccurrence) {
         retryCount.set(0);
      } else {
         retryCount.incrementAndGet();
      }

      boolean retriesExhausted = actionConf.getMaxNumRetries() > 0 && retryCount.get() >= actionConf.getMaxNumRetries();
      boolean isTimeoutTypeRecord = timeoutType != null && timeoutType.equals(TimeoutType.RECORD);
      if (actionConf.passRecordsAllowed() && (actionConf.getAction().equals(ResponseAction.ERROR_RECORD) || !actionConf.getAction().equals(ResponseAction.STAGE_ERROR) && (retriesExhausted || isTimeoutTypeRecord))) {
         PassthroughAttributes passthroughAttributes = buildPassthroughAttributes(actionConf, firstOccurrence ? 0 : retryCount.get(), forTimeout, timeoutType);
         if (actionConf.isPassRecord() && (timeoutType == null || timeoutType != null && !timeoutType.equals(TimeoutType.RECORD))) {
            passthroughAttributes.setSendToOutput(true);
         }

         return passthroughAttributes;
      } else {
         long backoff = actionConf.getBackoffInterval();
         switch (actionConf.getAction()) {
            case STAGE_ERROR:
               throw (StageException)createConfiguredErrorFunction.apply(null);
            case ERROR_RECORD:
            default:
               break;
            case RETRY_IMMEDIATELY:
               if (retriesExhausted) {
                  throw (StageException)createConfiguredErrorFunction.apply(null);
               }
               break;
            case RETRY_EXPONENTIAL_BACKOFF:
            case RETRY_LINEAR_BACKOFF:
               if (retriesExhausted) {
                  throw (StageException)createConfiguredErrorFunction.apply(null);
               }

               long updatedBackoff;
               if (actionConf.getAction() == ResponseAction.RETRY_EXPONENTIAL_BACKOFF) {
                  updatedBackoff = firstOccurrence ? backoff : backoffIntervalExponential.get() * 2L;
                  backoffIntervalExponential.set(updatedBackoff);
               } else {
                  updatedBackoff = firstOccurrence ? backoff : backoffIntervalLinear.get() + backoff;
                  backoffIntervalLinear.set(updatedBackoff);
               }

               if (LOG.isDebugEnabled()) {
                  LOG.debug("Applying backoff for {} ms", updatedBackoff);
               }

               ThreadUtil.sleep(updatedBackoff);
         }

         return null;
      }
   }

   public static TimeoutType findTimeoutType(Exception eException) {
      if (eException instanceof ProcessingException) {
         eException = (Exception)eException.getCause();
      }

      Throwable throwable = !(eException instanceof SocketTimeoutException) && !(eException instanceof TimeoutException) && !(eException instanceof ConnectException) ? ExceptionUtils.findSpecificCause(eException, SocketTimeoutException.class) : eException;
      if (throwable == null) {
         return TimeoutType.NONE;
      } else if (((Throwable)throwable).getMessage() == null) {
         return TimeoutType.UNKNOWN;
      } else if (((Throwable)throwable).getMessage().contains(TimeoutType.CONNECTION.getMessage())) {
         return TimeoutType.CONNECTION;
      } else if (((Throwable)throwable).getMessage().contains(TimeoutType.READ.getMessage())) {
         return TimeoutType.READ;
      } else if (((Throwable)throwable).getMessage().contains(TimeoutType.REQUEST.getMessage())) {
         return TimeoutType.REQUEST;
      } else {
         return ((Throwable)throwable).getMessage().contains(TimeoutType.RECORD.getMessage()) ? TimeoutType.RECORD : TimeoutType.UNKNOWN;
      }
   }

   private static PassthroughAttributes buildPassthroughAttributes(HttpResponseActionConfigBean actionConf, int retries, boolean forTimeout, TimeoutType timeoutType) {
      PassthroughAttributes passthroughAttributes = new PassthroughAttributes();
      passthroughAttributes.setError(forTimeout ? Errors.HTTP_102 : Errors.HTTP_101);
      passthroughAttributes.setStatus(actionConf.getStatusCode());
      passthroughAttributes.setAction(actionConf.getAction());
      passthroughAttributes.setRetries(retries);
      passthroughAttributes.setSendToError(true);
      passthroughAttributes.setTimeoutType(timeoutType);
      return passthroughAttributes;
   }

   public static String encodeUrl(String url) {
      String encodedUrl = null;
      if (isValidUrl(url)) {
         try {
            String decodedUrl = null;

            try {
               decodedUrl = URIUtil.decode(url);
            } catch (URIException var5) {
               decodedUrl = url;
            }

            String[] urlParts = decodedUrl.split("#");

            for(int i = 0; i < urlParts.length; ++i) {
               urlParts[i] = URIUtil.encodePathQuery(urlParts[i]);
            }

            encodedUrl = String.join("#", urlParts);
         } catch (URIException var6) {
            throw new StageException(Errors.HTTP_110, new Object[]{url, var6.getMessage()});
         }
      }

      return encodedUrl;
   }

   private static boolean isValidUrl(String url) {
      try {
         new URL(url);
         return true;
      } catch (MalformedURLException var2) {
         throw new StageException(Errors.HTTP_111, new Object[]{url, var2.getMessage()});
      }
   }
}
