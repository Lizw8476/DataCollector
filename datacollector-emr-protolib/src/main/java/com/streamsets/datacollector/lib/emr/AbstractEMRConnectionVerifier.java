package com.streamsets.datacollector.lib.emr;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.AmazonS3Exception;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnectionGroups;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractEMRConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractEMRConnectionVerifier.class);

   protected void validateS3URI(AmazonS3 s3Client, String s3Uri, List issues, ErrorCode malformedErrorCode, ErrorCode nonExistentErrorCode, String configPath, String configName) {
      try {
         URI s3Url = new URI(s3Uri);
         String bucketName = s3Url.getHost();
         if (!s3Client.doesBucketExistV2(bucketName)) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRClusterConnectionGroups.EMR.name(), configPath, nonExistentErrorCode, new Object[]{configName, bucketName, s3Uri}));
         }
      } catch (URISyntaxException var10) {
         LOG.error("URISyntaxException attempting to parse S3 URI (for {}) of {}", new Object[]{configName, s3Uri, var10});
         issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRClusterConnectionGroups.EMR.name(), configPath, malformedErrorCode, new Object[]{configName, s3Uri}));
      } catch (AmazonS3Exception var11) {
         if ("InvalidAccessKeyId".equals(var11.getErrorCode())) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRClusterConnectionGroups.EMR.name(), "connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0515, new Object[0]));
         } else if ("SignatureDoesNotMatch".equals(var11.getErrorCode())) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRClusterConnectionGroups.EMR.name(), "connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0520, new Object[0]));
         } else {
            LOG.error(String.format("Unrecognized error attempting to validate S3 URI: %s", s3Uri), var11);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(EMRClusterConnectionGroups.EMR.name(), configPath, EMRErrors.EMR_0550, new Object[]{var11.getMessage()}));
         }
      }

   }
}
