package com.streamsets.pipeline.stage.bigquery.enterprise.lib;

import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.apache.v2.ApacheHttpTransport;
import com.google.auth.Credentials;
import com.google.auth.http.HttpTransportFactory;
import com.google.cloud.TransportOptions;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryOptions;
import com.google.cloud.http.HttpTransportOptions;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.googlecloud.BigQueryCredentialsConfig;
import com.streamsets.pipeline.stage.bigquery.enterprise.configuration.BigQueryProxyConfig;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Groups;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.client.HttpClient;
import org.apache.http.conn.routing.HttpRoutePlanner;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.client.ProxyAuthenticationStrategy;
import org.apache.http.impl.conn.DefaultProxyRoutePlanner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigQueryStagesCommon {
   static final Logger LOG = LoggerFactory.getLogger(BigQueryStagesCommon.class);

   public static BigQuery getBigQueryService(Stage.Context context, BigQueryCredentialsConfig credentialsConfig, BigQueryProxyConfig proxyConfig, List issues) {
      BigQuery[] bigQueryService = new BigQuery[1];
      credentialsConfig.getCredentialsProvider(context, issues).ifPresent((provider) -> {
         try {
            Optional.ofNullable(provider.getCredentials()).ifPresent((providedCredentials) -> {
               bigQueryService[0] = getBigQueryService(credentialsConfig.getProjectId(), providedCredentials, proxyConfig);
            });
         } catch (IOException var7) {
            LOG.error(Errors.GOOGLE_BIGQUERY_04.getMessage(), var7);
            bigQueryService[0] = null;
            issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.credentials.connection.credentialsProvider", Errors.GOOGLE_BIGQUERY_04, new Object[]{var7}));
         }

      });
      return bigQueryService[0];
   }

   public static BigQuery getBigQueryService(String projectId, Credentials credentials, BigQueryProxyConfig proxyConfig) {
      BigQueryOptions.Builder builder = BigQueryOptions.newBuilder();
      if (proxyConfig.isEnableProxy()) {
         TransportOptions transportOptions = HttpTransportOptions.newBuilder().setHttpTransportFactory(getHttpTransportFactory(proxyConfig)).build();
         builder.setTransportOptions(transportOptions);
      }

      BigQueryOptions options = ((BigQueryOptions.Builder)((BigQueryOptions.Builder)builder.setCredentials(credentials)).setProjectId(projectId)).build();
      return (BigQuery)options.getService();
   }

   public static HttpTransportFactory getHttpTransportFactory(BigQueryProxyConfig proxyConfig) {
      HttpHost proxyHostDetails = new HttpHost(proxyConfig.getHost(), proxyConfig.getPort());
      HttpRoutePlanner httpRoutePlanner = new DefaultProxyRoutePlanner(proxyHostDetails);
      CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
      credentialsProvider.setCredentials(new AuthScope(proxyHostDetails.getHostName(), proxyHostDetails.getPort()), new UsernamePasswordCredentials(proxyConfig.getUsername(), proxyConfig.getPassword().get()));
      HttpClient httpClient = ApacheHttpTransport.newDefaultHttpClientBuilder().setRoutePlanner(httpRoutePlanner).setProxyAuthenticationStrategy(ProxyAuthenticationStrategy.INSTANCE).setDefaultCredentialsProvider(credentialsProvider).build();
      HttpTransport httpTransport = new ApacheHttpTransport(httpClient);
      return () -> {
         return httpTransport;
      };
   }

   private BigQueryStagesCommon() {
      throw new IllegalStateException("Instantiation of this class is not allowed");
   }
}
