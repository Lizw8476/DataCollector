package com.streamsets.pipeline.stage.origin.restservice;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.origin.httpserver.PushHttpReceiver;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import com.streamsets.pipeline.stage.util.http.HttpStageUtil;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;

public class RestServiceReceiver extends PushHttpReceiver {
   public static final String STATUS_CODE_RECORD_HEADER_ATTR_NAME = "responseStatusCode";
   public static final String RESPONSE_HEADER_ATTR_NAME_PREFIX = "responseHeader_";
   public static final String RAW_DATA_RECORD_HEADER_ATTR_NAME = "rawPayloadRecord";
   static final String EMPTY_PAYLOAD_RECORD_HEADER_ATTR_NAME = "emptyPayloadRecord";
   static final String GATEWAY_SECRET = "GATEWAY_SECRET";
   private final HttpConfigs httpConfigs;
   private final ResponseConfigBean responseConfig;
   private DataGeneratorFactory dataGeneratorFactory;

   RestServiceReceiver(HttpConfigs httpConfigs, int maxRequestSizeMB, DataParserFormatConfig dataParserFormatConfig, ResponseConfigBean responseConfig) {
      super(httpConfigs, maxRequestSizeMB, dataParserFormatConfig);
      this.httpConfigs = httpConfigs;
      this.responseConfig = responseConfig;
   }

   public List init(Stage.Context context) {
      this.dataGeneratorFactory = this.responseConfig.dataGeneratorFormatConfig.getDataGeneratorFactory();
      return super.init(context);
   }

   @VisibleForTesting
   private DataGeneratorFactory getGeneratorFactory() {
      return this.dataGeneratorFactory;
   }

   public boolean process(HttpServletRequest req, InputStream is, HttpServletResponse resp) throws IOException {
      is = this.createBoundInputStream(is);
      BatchContext batchContext = this.getContext().startBatch();
      ErrorRecordHandler errorRecordHandler = new DefaultErrorRecordHandler(this.getContext(), batchContext);
      List requestRecords = this.parseRequestPayload(req, is, errorRecordHandler);
      if (CollectionUtils.isEmpty(requestRecords)) {
         requestRecords.add(this.createEmptyPayloadRecord(req));
      }

      Iterator var7 = requestRecords.iterator();

      while(var7.hasNext()) {
         Record record = (Record)var7.next();
         batchContext.getBatchMaker().addRecord(record, new String[0]);
      }

      boolean returnValue = this.getContext().processBatch(batchContext);
      int responseStatusCode = 200;
      Set statusCodesFromResponse = new HashSet();
      String errorMessage = null;
      List successRecords = new ArrayList();
      List errorRecords = new ArrayList();
      Iterator var13 = batchContext.getSourceResponseRecords().iterator();

      Record responseEnvelopeRecord;
      while(var13.hasNext()) {
         responseEnvelopeRecord = (Record)var13.next();
         Record.Header header = responseEnvelopeRecord.getHeader();
         String statusCode = header.getAttribute("responseStatusCode");
         if (statusCode != null) {
            statusCodesFromResponse.add(Integer.valueOf(statusCode));
         }

         if (header.getErrorMessage() == null) {
            successRecords.add(responseEnvelopeRecord);
         } else {
            errorMessage = header.getErrorMessage();
            errorRecords.add(responseEnvelopeRecord);
         }

         Iterator var17 = header.getAttributeNames().iterator();

         while(var17.hasNext()) {
            String attributeName = (String)var17.next();
            if (attributeName.startsWith("responseHeader_")) {
               resp.addHeader(attributeName.replace("responseHeader_", ""), header.getAttribute(attributeName));
            }
         }
      }

      if (statusCodesFromResponse.size() == 1) {
         responseStatusCode = (Integer)statusCodesFromResponse.iterator().next();
      } else if (statusCodesFromResponse.size() > 1) {
         responseStatusCode = 207;
      }

      List responseRecords = new ArrayList();
      if (this.responseConfig.sendRawResponse) {
         responseRecords.addAll(successRecords);
         responseRecords.addAll(errorRecords);
      } else {
         responseEnvelopeRecord = HttpStageUtil.createEnvelopeRecord(this.getContext(), this.getParserFactory(), successRecords, errorRecords, responseStatusCode, errorMessage, this.responseConfig.dataFormat);
         responseRecords.add(responseEnvelopeRecord);
      }

      resp.setStatus(responseStatusCode);
      resp.setContentType(HttpStageUtil.getContentType(this.responseConfig.dataFormat));

      try {
         DataGenerator dataGenerator = this.getGeneratorFactory().getGenerator(resp.getOutputStream());

         try {
            Iterator var26 = responseRecords.iterator();

            while(var26.hasNext()) {
               Record record = (Record)var26.next();
               dataGenerator.write(record);
               dataGenerator.flush();
            }
         } catch (Throwable var20) {
            if (dataGenerator != null) {
               try {
                  dataGenerator.close();
               } catch (Throwable var19) {
                  var20.addSuppressed(var19);
               }
            }

            throw var20;
         }

         if (dataGenerator != null) {
            dataGenerator.close();
         }

         return returnValue;
      } catch (DataGeneratorException var21) {
         throw new IOException(var21);
      }
   }

   private Record createEmptyPayloadRecord(HttpServletRequest req) {
      Map<String, String> customHeaderAttributes = this.getCustomHeaderAttributes(req);
      Record placeholderRecord = this.getContext().createRecord("emptyPayload");
      placeholderRecord.set(Field.createListMap(new LinkedHashMap()));
      customHeaderAttributes.forEach((key, value) -> {
         placeholderRecord.getHeader().setAttribute(key, value);
      });
      placeholderRecord.getHeader().setAttribute("emptyPayloadRecord", "true");
      return placeholderRecord;
   }

   public boolean validate(HttpServletRequest req, HttpServletResponse res) throws IOException {
      if (this.httpConfigs.useApiGateway()) {
         String gatewaySecretHeaderVal = req.getHeader("GATEWAY_SECRET");
         return StringUtils.equals(gatewaySecretHeaderVal, this.httpConfigs.getGatewaySecret());
      } else {
         return super.validate(req, res);
      }
   }
}
