package com.streamsets.pipeline.stage.common.s3;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.origin.s3.Groups;
import java.util.List;

public class S3ConnectionCreator {
   private S3ConnectionCreator() {
   }

   public static void destroyS3Client(AmazonS3 s3Client) {
      if (s3Client != null) {
         s3Client.shutdown();
      }

   }

   public static AmazonS3 createS3Client(AwsS3Connection connection, Stage.Context context, String configPrefix, List issues, int maxErrorRetries, boolean usePathAddressModel) {
      if (connection.useRegion && connection.region == AwsRegion.OTHER && (connection.endpoint == null || connection.endpoint.isEmpty())) {
         issues.add(context.createConfigIssue(Groups.S3.name(), configPrefix + "endpoint", com.streamsets.pipeline.stage.origin.s3.Errors.S3_SPOOLDIR_10, new Object[0]));
      }

      if (connection.isCustomEndpoint && connection.signingRegion == AwsRegion.OTHER && (connection.specifiedCustomRegion == null || connection.specifiedCustomRegion.isEmpty())) {
         issues.add(context.createConfigIssue(Groups.S3.name(), configPrefix + "specifiedCustomRegion", com.streamsets.pipeline.stage.origin.s3.Errors.S3_SPOOLDIR_15, new Object[0]));
      }

      AmazonS3 s3Client = null;
      if (issues.isEmpty()) {
         Regions region = connection.useRegion ? AWSUtil.getRegion(connection.region, connection.endpoint) : Regions.DEFAULT_REGION;
         AWSCredentialsProvider credentials = AWSUtil.getCredentialsProvider(connection.awsConfig, connection.proxyConfig, context, region, connection.endpoint);
         ClientConfiguration clientConfig = AWSUtil.getClientConfiguration(connection.proxyConfig);
         if (maxErrorRetries >= 0) {
            clientConfig.setMaxErrorRetry(maxErrorRetries);
         }

         AmazonS3ClientBuilder builder = (AmazonS3ClientBuilder)((AmazonS3ClientBuilder)((AmazonS3ClientBuilder)((AmazonS3ClientBuilder)AmazonS3ClientBuilder.standard().withCredentials(credentials)).withClientConfiguration(clientConfig)).withChunkedEncodingDisabled(connection.awsConfig.disableChunkedEncoding)).withPathStyleAccessEnabled(usePathAddressModel);
         if (connection.useRegion && connection.region == AwsRegion.OTHER) {
            String signingRegion = null;
            if (connection.isCustomEndpoint && connection.signingRegion == AwsRegion.OTHER) {
               signingRegion = connection.specifiedCustomRegion;
            } else if (connection.isCustomEndpoint) {
               signingRegion = connection.signingRegion.getId();
            }

            builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(connection.endpoint, signingRegion));
         } else if (connection.useRegion) {
            builder.withRegion(connection.region.getId());
         } else {
            builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration("s3.amazonaws.com", null));
         }

         s3Client = (AmazonS3)builder.build();
      }

      return s3Client;
   }
}
