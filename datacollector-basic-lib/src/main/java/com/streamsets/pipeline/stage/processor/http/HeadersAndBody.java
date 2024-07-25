package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.lib.http.HttpMethod;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.MultivaluedMap;

public class HeadersAndBody {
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
