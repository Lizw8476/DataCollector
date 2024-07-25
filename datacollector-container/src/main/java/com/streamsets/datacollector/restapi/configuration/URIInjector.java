package com.streamsets.datacollector.restapi.configuration;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class URIInjector implements Factory<URI> {
   private URI uri;

   @Inject
   public URIInjector(HttpServletRequest request) {
      try {
         this.uri = new URI(URLEncoder.encode(request.getRequestURI(), "UTF-8"));
      } catch (UnsupportedEncodingException | URISyntaxException var3) {
         throw new RuntimeException(var3);
      }
   }

   public URI provide() {
      return this.uri;
   }

   public void dispose(URI uri) {
   }
}
