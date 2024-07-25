package com.streamsets.datacollector.lib.emr.validation;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.services.omics.model.NotSupportedOperationException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.AmazonS3Exception;
import com.streamsets.datacollector.lib.emr.EMRErrors;
import java.net.URI;
import java.net.URISyntaxException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class S3ClientValidator {
   private static final Logger LOG = LoggerFactory.getLogger(S3ClientValidator.class);
   private final IssueCollector issueCollector;
   private AmazonS3 s3Client;

   public S3ClientValidator(IssueCollector issueCollector, AWSCredentialsProvider credentialsProvider, String region) {
      this.issueCollector = issueCollector;
      this.s3Client = (AmazonS3)((AmazonS3ClientBuilder)((AmazonS3ClientBuilder)AmazonS3ClientBuilder.standard().withCredentials(credentialsProvider)).withRegion(region)).build();
   }

   public void validateS3URI(String s3Uri, String configPath, String configName) {
      try {
         URI s3Url = new URI(s3Uri);
         String bucketName = s3Url.getHost();
         if (!this.s3Client.doesBucketExistV2(bucketName)) {
            this.issueCollector.add(configPath, EMRErrors.EMR_1110, configName, bucketName, s3Uri);
         }
      } catch (URISyntaxException var6) {
         LOG.error("URISyntaxException attempting to parse S3 URI (for {}) of {}", new Object[]{configName, s3Uri, var6});
         this.issueCollector.add(configPath, EMRErrors.EMR_1100, configName, s3Uri);
      } catch (AmazonS3Exception var7) {
         this.addIssue(s3Uri, configPath, var7);
         throw new EMRClusterConnectionVerifierException();
      }

   }

   private void addIssue(String s3Uri, String configPath, AmazonS3Exception e) {
      switch (AWSErrorCodes.fromCodeName(e.getErrorCode())) {
         case INVALID_ACCESS_KEY_ID:
            this.issueCollector.add("connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0515);
            break;
         case SIGNATURE_DOES_NOT_MATCH:
            this.issueCollector.add("connection.awsConfig.awsSecretAccessKey", EMRErrors.EMR_0520);
            break;
         case UNKNOWN:
            LOG.error(String.format("Unrecognized error attempting to validate S3 URI: %s", s3Uri), e);
            this.issueCollector.add(configPath, EMRErrors.EMR_0550, e.getMessage());
            break;
         default:
            throw new NotSupportedOperationException(e.getErrorCode() + " is unrecognized");
      }

   }

   public void shutdown() {
      if (this.s3Client != null) {
         this.s3Client.shutdown();
      }

   }
}
