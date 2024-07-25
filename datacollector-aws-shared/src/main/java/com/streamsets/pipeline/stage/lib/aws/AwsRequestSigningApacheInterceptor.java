package com.streamsets.pipeline.stage.lib.aws;

import com.amazonaws.DefaultRequest;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.Signer;
import com.amazonaws.http.HttpMethodName;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.apache.http.Header;
import org.apache.http.HttpEntityEnclosingRequest;
import org.apache.http.HttpException;
import org.apache.http.HttpHost;
import org.apache.http.HttpRequest;
import org.apache.http.HttpRequestInterceptor;
import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.BasicHttpEntity;
import org.apache.http.message.BasicHeader;
import org.apache.http.protocol.HttpContext;

public class AwsRequestSigningApacheInterceptor implements HttpRequestInterceptor {
   private final String service;
   private final Signer signer;
   private final AWSCredentialsProvider awsCredentialsProvider;

   public AwsRequestSigningApacheInterceptor(String service, Signer signer, AWSCredentialsProvider awsCredentialsProvider) {
      this.service = service;
      this.signer = signer;
      this.awsCredentialsProvider = awsCredentialsProvider;
   }

   public void process(HttpRequest request, HttpContext context) throws HttpException, IOException {
      URIBuilder uriBuilder;
      try {
         uriBuilder = new URIBuilder(request.getRequestLine().getUri());
      } catch (URISyntaxException var10) {
         throw new IOException("Invalid URI", var10);
      }

      DefaultRequest signableRequest = new DefaultRequest(this.service);
      HttpHost host = (HttpHost)context.getAttribute("http.target_host");
      if (host != null) {
         signableRequest.setEndpoint(URI.create(host.toURI()));
      }

      HttpMethodName httpMethod = HttpMethodName.fromValue(request.getRequestLine().getMethod());
      signableRequest.setHttpMethod(httpMethod);

      try {
         signableRequest.setResourcePath(uriBuilder.build().getRawPath());
      } catch (URISyntaxException var9) {
         throw new IOException("Invalid URI", var9);
      }

      HttpEntityEnclosingRequest httpEntityEnclosingRequest;
      if (request instanceof HttpEntityEnclosingRequest) {
         httpEntityEnclosingRequest = (HttpEntityEnclosingRequest)request;
         if (httpEntityEnclosingRequest.getEntity() != null) {
            signableRequest.setContent(httpEntityEnclosingRequest.getEntity().getContent());
         }
      }

      signableRequest.setParameters(nvpToMapParams(uriBuilder.getQueryParams()));
      signableRequest.setHeaders(headerArrayToMap(request.getAllHeaders()));
      this.signer.sign(signableRequest, this.awsCredentialsProvider.getCredentials());
      request.setHeaders(mapToHeaderArray(signableRequest.getHeaders()));
      if (request instanceof HttpEntityEnclosingRequest) {
         httpEntityEnclosingRequest = (HttpEntityEnclosingRequest)request;
         if (httpEntityEnclosingRequest.getEntity() != null) {
            BasicHttpEntity basicHttpEntity = new BasicHttpEntity();
            basicHttpEntity.setContent(signableRequest.getContent());
            httpEntityEnclosingRequest.setEntity(basicHttpEntity);
         }
      }

   }

   private static Map nvpToMapParams(List params) {
      Map parameterMap = new TreeMap(String.CASE_INSENSITIVE_ORDER);
      Iterator var2 = params.iterator();

      while(var2.hasNext()) {
         NameValuePair nvp = (NameValuePair)var2.next();
         List argsList = (List)parameterMap.computeIfAbsent(nvp.getName(), (k) -> {
            return new ArrayList();
         });
         argsList.add(nvp.getValue());
      }

      return parameterMap;
   }

   private static Map headerArrayToMap(Header[] headers) {
      Map headersMap = new TreeMap(String.CASE_INSENSITIVE_ORDER);
      Header[] var2 = headers;
      int var3 = headers.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         Header header = var2[var4];
         if (!skipHeader(header)) {
            headersMap.put(header.getName(), header.getValue());
         }
      }

      return headersMap;
   }

   private static boolean skipHeader(Header header) {
      return "content-length".equalsIgnoreCase(header.getName()) && "0".equals(header.getValue()) || "host".equalsIgnoreCase(header.getName());
   }

   private static Header[] mapToHeaderArray(Map mapHeaders) {
      Header[] headers = new Header[mapHeaders.size()];
      int i = 0;

      Map.Entry headerEntry;
      for(Iterator var3 = mapHeaders.entrySet().iterator(); var3.hasNext(); headers[i++] = new BasicHeader((String)headerEntry.getKey(), (String)headerEntry.getValue())) {
         headerEntry = (Map.Entry)var3.next();
      }

      return headers;
   }
}
