package com.streamsets.pipeline.stage.origin.httpserver;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiver;
import com.streamsets.pipeline.lib.io.OverrunInputStream;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;

public class PushHttpReceiver implements HttpReceiver {
   private static final String PATH_HEADER = "path";
   private static final String QUERY_STRING_HEADER = "queryString";
   public static final String METHOD_HEADER = "method";
   private static final String REMOTE_HOST = "remoteHost";
   static final String MAXREQUEST_SYS_PROP = "com.streamsets.httpserverpushsource.maxrequest.mb";
   private final HttpConfigs httpConfigs;
   private final int maxRequestSizeMB;
   private int maxRequestSize;
   private final DataParserFormatConfig dataParserFormatConfig;
   private PushSource.Context context;
   private DataParserFactory parserFactory;
   private AtomicLong counter = new AtomicLong();

   private static int getMaxRequestSizeMBLimit() {
      return Integer.parseInt(System.getProperty("com.streamsets.httpserverpushsource.maxrequest.mb", "100"));
   }

   public PushHttpReceiver(HttpConfigs httpConfigs, int maxRequestSizeMB, DataParserFormatConfig dataParserFormatConfig) {
      this.httpConfigs = httpConfigs;
      this.maxRequestSizeMB = maxRequestSizeMB;
      this.dataParserFormatConfig = dataParserFormatConfig;
   }

   public PushSource.Context getContext() {
      return this.context;
   }

   public List init(Stage.Context context) {
      this.context = (PushSource.Context)context;
      this.parserFactory = this.dataParserFormatConfig.getParserFactory();
      List issues = new ArrayList();
      if (this.maxRequestSizeMB > getMaxRequestSizeMBLimit()) {
         issues.add(this.getContext().createConfigIssue("HTTP", "maxRequestSizeMB", Errors.HTTP_SERVER_PUSH_00, new Object[]{this.maxRequestSizeMB, getMaxRequestSizeMBLimit()}));
      } else {
         this.maxRequestSize = this.maxRequestSizeMB * 1000 * 1000;
      }

      return issues;
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

   }

   public boolean isApplicationIdEnabled() {
      return this.httpConfigs.isApplicationIdEnabled();
   }

   public List getAppIds() {
      return this.httpConfigs.getAppIds();
   }

   public boolean isAppIdViaQueryParamAllowed() {
      return this.httpConfigs.isAppIdViaQueryParamAllowed();
   }

   public String getUriPath() {
      return "/";
   }

   public boolean validate(HttpServletRequest req, HttpServletResponse res) throws IOException {
      return true;
   }

   @VisibleForTesting
   protected DataParserFactory getParserFactory() {
      return this.parserFactory;
   }

   @VisibleForTesting
   int getMaxRequestSize() {
      return this.maxRequestSize;
   }

   protected InputStream createBoundInputStream(InputStream is) throws IOException {
      return new OverrunInputStream(is, this.getMaxRequestSize(), true);
   }

   public boolean process(HttpServletRequest req, InputStream is, HttpServletResponse resp) throws IOException {
      is = this.createBoundInputStream(is);
      BatchContext batchContext = this.getContext().startBatch();
      ErrorRecordHandler errorRecordHandler = new DefaultErrorRecordHandler(this.getContext(), batchContext);
      List records = this.parseRequestPayload(req, is, errorRecordHandler);
      Iterator var7 = records.iterator();

      while(var7.hasNext()) {
         Record record = (Record)var7.next();
         batchContext.getBatchMaker().addRecord(record, new String[0]);
      }

      return this.getContext().processBatch(batchContext);
   }

   protected List parseRequestPayload(HttpServletRequest req, InputStream is, ErrorRecordHandler errorRecordHandler) throws IOException {
      Map customHeaderAttributes = this.getCustomHeaderAttributes(req);
      String requestId = System.currentTimeMillis() + "." + this.counter.getAndIncrement();

      try {
         DataParser parser = this.getParserFactory().getParser(requestId, is, "0");

         List records;
         try {
            records = this.parseRecords(parser, customHeaderAttributes, errorRecordHandler);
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

         return records;
      } catch (DataParserException var12) {
         throw new IOException(var12);
      }
   }

   private List parseRecords(DataParser parser, Map<String, String> customHeaderAttributes, ErrorRecordHandler errorRecordHandler) throws IOException {
      List records = new ArrayList();
      Record record = null;

      try {
         for(record = parser.parse(); record != null; record = parser.parse()) {
            Record finalRecord = record;
            customHeaderAttributes.forEach((key, value) -> {
               finalRecord.getHeader().setAttribute(key, value);
            });
            records.add(finalRecord);
         }
      } catch (OnRecordErrorException var7) {
         errorRecordHandler.onError(var7);
      } catch (StageException var8) {
         errorRecordHandler.onError(new OnRecordErrorException(record, var8.getErrorCode(), var8.getParams()));
      } catch (Exception var9) {
         errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HTTP_SERVER_PUSH_01, new Object[]{var9.getMessage(), var9}));
      }

      return records;
   }

   protected Map getCustomHeaderAttributes(HttpServletRequest req) {
      Map customHeaderAttributes = new HashMap();
      customHeaderAttributes.put("path", StringUtils.stripToEmpty(req.getServletPath()));
      customHeaderAttributes.put("queryString", StringUtils.stripToEmpty(req.getQueryString()));
      customHeaderAttributes.put("method", StringUtils.stripToEmpty(req.getMethod()));
      customHeaderAttributes.put("remoteHost", StringUtils.stripToEmpty(req.getRemoteHost()));
      Enumeration headerNames = req.getHeaderNames();
      if (headerNames != null) {
         while(headerNames.hasMoreElements()) {
            String headerName = (String)headerNames.nextElement();
            customHeaderAttributes.put(headerName, req.getHeader(headerName));
         }
      }

      return customHeaderAttributes;
   }
}
