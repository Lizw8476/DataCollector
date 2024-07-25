package com.streamsets.pipeline.lib.http;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import io.airlift.compress.snappy.SnappyFramedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpReceiverServlet extends HttpServlet {
   private static final Logger LOG = LoggerFactory.getLogger(HttpReceiverServlet.class);
   private final HttpReceiver receiver;
   private final BlockingQueue errorQueue;
   private final Meter invalidRequestMeter;
   protected final Meter errorRequestMeter;
   protected final Meter requestMeter;
   private final Timer requestTimer;
   private volatile boolean shuttingDown;
   private static final String NIFI_TRANSACTION_HEADER = "x-nifi-transaction-id";
   private static final String NIFI_RESPONSE = "application/flowfile-v3";

   public HttpReceiverServlet(Stage.Context context, HttpReceiver receiver, BlockingQueue errorQueue) {
      this.receiver = receiver;
      this.errorQueue = errorQueue;
      this.invalidRequestMeter = context.createMeter("invalidRequests");
      this.errorRequestMeter = context.createMeter("errorRequests");
      this.requestMeter = context.createMeter("requests");
      this.requestTimer = context.createTimer("requests");
   }

   protected HttpReceiver getReceiver() {
      return this.receiver;
   }

   @VisibleForTesting
   protected static Map getQueryParameters(HttpServletRequest request) {
      Map queryParameters = new HashMap();
      String queryString = request.getQueryString();
      if (!StringUtils.isEmpty(queryString)) {
         String[] parameters = queryString.split("&");
         String[] var4 = parameters;
         int var5 = parameters.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            String parameter = var4[var6];
            String[] keyValuePair = parameter.split("=");
            String[] values = (String[])queryParameters.get(keyValuePair[0]);
            values = (String[])ArrayUtils.add(values, keyValuePair.length == 1 ? "" : keyValuePair[1]);
            queryParameters.put(keyValuePair[0], values);
         }
      }

      return queryParameters;
   }

   @VisibleForTesting
   protected boolean validateAppId(HttpServletRequest req, HttpServletResponse res) throws IOException {
      boolean valid = false;
      List ourAppIds = null;

      try {
         ourAppIds = this.getReceiver().getAppIds();
      } catch (StageException var8) {
         throw new IOException("Cant resolve credential value", var8);
      }

      String requestor = req.getRemoteAddr() + ":" + req.getRemotePort();
      String reqAppId = req.getHeader("X-SDC-APPLICATION-ID");
      if (reqAppId == null && this.receiver.isAppIdViaQueryParamAllowed()) {
         String[] ids = (String[])getQueryParameters(req).get("sdcApplicationId");
         if (ids != null && ids.length > 0) {
            reqAppId = ids[0];
         }
      }

      if (reqAppId == null) {
         LOG.warn("Request from '{}' missing appId, rejected", requestor);
         res.sendError(403, "Missing 'appId'");
      } else {
         for(int counter = 0; counter < ourAppIds.size() && !valid; ++counter) {
            valid = ((CredentialValue)ourAppIds.get(counter)).get().equals(reqAppId);
         }

         if (!valid) {
            LOG.warn("Request from {} rejected due to invalid appid {}", requestor, reqAppId);
            res.sendError(403, "Invalid 'appId'");
         }
      }

      return valid;
   }

   protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      if (!this.getReceiver().isApplicationIdEnabled() || this.validateAppId(req, res)) {
         LOG.debug("Validation from '{}', OK", req.getRemoteAddr());
         res.setHeader("X-SDC-PING", "ping");
         res.setStatus(200);
         if (res.getHeaderNames().contains("x-nifi-transaction-id")) {
            res.setHeader("Accept", "application/flowfile-v3");
         }
      }

   }

   @VisibleForTesting
   boolean validatePostRequest(HttpServletRequest req, HttpServletResponse res) throws IOException {
      boolean valid = false;
      if (!this.getReceiver().isApplicationIdEnabled() || this.validateAppId(req, res)) {
         String compression = req.getHeader("X-SDC-COMPRESSION");
         if (compression == null) {
            valid = true;
         } else if ("snappy".equals(compression)) {
            valid = true;
         } else {
            String requestor = req.getRemoteAddr() + ":" + req.getRemotePort();
            LOG.warn("Invalid compression '{}' in request from '{}', returning error", compression, requestor);
            res.sendError(415, "Unsupported compression: " + compression);
         }
      }

      return valid && this.getReceiver().validate(req, res);
   }

   protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
      this.doPost(req, resp);
   }

   protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
      String requestor = req.getRemoteAddr() + ":" + req.getRemotePort();
      if (this.isShuttingDown()) {
         LOG.debug("Shutting down, discarding incoming request from '{}'", requestor);
         resp.setStatus(410);
      } else if (this.validatePostRequest(req, resp)) {
         long start = System.currentTimeMillis();
         LOG.debug("Request accepted from '{}'", requestor);

         try {
            InputStream in = req.getInputStream();

            try {
               InputStream is = in;
               String compression = req.getHeader("X-SDC-COMPRESSION");
               if (compression == null) {
                  compression = req.getHeader("Content-Encoding");
               }

               if (compression != null) {
                  switch (compression) {
                     case "snappy":
                        is = new SnappyFramedInputStream(in, true);
                        break;
                     case "gzip":
                        is = new GZIPInputStream(in);
                        break;
                     default:
                        throw new IOException(Utils.format("It shouldn't happen, unexpected compression '{}'", new Object[]{compression}));
                  }
               }

               LOG.debug("Processing request from '{}'", requestor);
               this.processRequest(req, (InputStream)is, resp);
            } catch (Throwable var17) {
               if (in != null) {
                  try {
                     in.close();
                  } catch (Throwable var16) {
                     var17.addSuppressed(var16);
                  }
               }

               throw var17;
            }

            if (in != null) {
               in.close();
            }
         } catch (Exception var18) {
            this.errorQueue.offer(var18);
            this.errorRequestMeter.mark();
            LOG.warn("Error while processing request payload from '{}': {}", new Object[]{requestor, var18.toString(), var18});
            resp.sendError(500, var18.toString());
         } finally {
            this.requestTimer.update(System.currentTimeMillis() - start, TimeUnit.MILLISECONDS);
         }
      } else {
         this.invalidRequestMeter.mark();
      }

   }

   protected void processRequest(HttpServletRequest req, InputStream is, HttpServletResponse resp) throws IOException {
      if (this.getReceiver().process(req, is, resp)) {
         resp.setStatus(200);
         this.requestMeter.mark();
      } else {
         resp.sendError(500, "Record(s) didn't reach all destinations");
         this.errorRequestMeter.mark();
      }

   }

   @VisibleForTesting
   boolean isShuttingDown() {
      return this.shuttingDown;
   }

   public void setShuttingDown() {
      this.shuttingDown = true;
   }
}
