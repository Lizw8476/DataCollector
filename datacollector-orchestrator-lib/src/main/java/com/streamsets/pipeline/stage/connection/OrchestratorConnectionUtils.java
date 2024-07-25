package com.streamsets.pipeline.stage.connection;

import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import java.net.MalformedURLException;
import java.net.URL;

public class OrchestratorConnectionUtils {
   private static final String SLASH_SEPARATOR = "/";
   private static final String PORT_SEPARATOR = ":";
   private static final String PROTOCOL_SEPARATOR = "://";

   public static String getResolvedBaseUrl(String resolvedUrl) throws MalformedURLException {
      String baseUrl = null;
      URL url = new URL(resolvedUrl);
      baseUrl = url.getProtocol() + "://" + url.getHost();
      if (url.getPort() != -1) {
         baseUrl = baseUrl + ":" + url.getPort();
      }

      baseUrl = baseUrl + "/";
      return baseUrl;
   }

   public static String generateResolvedUrl(ELVars baseUrlVars, ELEval baseUrlEval, String baseUrl) throws ELEvalException {
      String resolvedBaseUrl = (String)baseUrlEval.eval(baseUrlVars, baseUrl, String.class);
      resolvedBaseUrl = formatUrl(resolvedBaseUrl);
      return resolvedBaseUrl;
   }

   public static String formatUrl(String url) {
      if (!url.endsWith("/")) {
         url = url + "/";
      }

      return url;
   }
}
