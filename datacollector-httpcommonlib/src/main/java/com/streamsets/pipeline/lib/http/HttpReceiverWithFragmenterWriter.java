package com.streamsets.pipeline.lib.http;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpReceiverWithFragmenterWriter implements HttpReceiver {
   private static final Logger LOG = LoggerFactory.getLogger(HttpReceiverWithFragmenterWriter.class);
   private final String uriPath;
   private final HttpConfigs httpConfigs;
   private final HttpRequestFragmenter fragmenter;
   private final FragmentWriter writer;

   public HttpReceiverWithFragmenterWriter(String uriPath, HttpConfigs httpConfigs, HttpRequestFragmenter fragmenter, FragmentWriter writer) {
      this.uriPath = uriPath;
      this.httpConfigs = httpConfigs;
      this.fragmenter = fragmenter;
      this.writer = writer;
   }

   @VisibleForTesting
   public HttpRequestFragmenter getFragmenter() {
      return this.fragmenter;
   }

   @VisibleForTesting
   public FragmentWriter getWriter() {
      return this.writer;
   }

   public List init(Stage.Context context) {
      return new ArrayList();
   }

   public void destroy() {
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
      return this.uriPath;
   }

   public boolean validate(HttpServletRequest req, HttpServletResponse res) throws IOException {
      return this.getFragmenter().validate(req, res);
   }

   public boolean process(HttpServletRequest req, InputStream is, HttpServletResponse resp) throws IOException {
      String requestor = req.getRemoteAddr() + ":" + req.getRemotePort();
      LOG.debug("Processing request from '{}'", requestor);
      List fragments = this.getFragmenter().fragment(is, this.writer.getMaxFragmentSizeKB(), this.httpConfigs.getMaxHttpRequestSizeKB());
      LOG.debug("Request from '{}' broken into '{}KB' fragments for writing", requestor, fragments.size());
      this.getWriter().write(fragments);
      return true;
   }
}
