package com.streamsets.datacollector.lib.emr.validation;

import com.amazonaws.SdkClientException;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.services.servicecatalog.AWSServiceCatalogClient;
import com.amazonaws.services.servicecatalog.AWSServiceCatalogClientBuilder;
import com.amazonaws.services.servicecatalog.model.AWSServiceCatalogException;
import com.amazonaws.services.servicecatalog.model.DescribeProductRequest;
import com.amazonaws.services.servicecatalog.model.ResourceNotFoundException;
import com.streamsets.datacollector.lib.emr.EMRErrors;
import com.streamsets.pipeline.stage.common.emr.EMRClusterConnection;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ServiceCatalogClientValidator {
   private static final Logger LOG = LoggerFactory.getLogger(ServiceCatalogClientValidator.class);
   private final AWSCredentialsProvider credentialsProvider;
   private final String region;
   private final IssueCollector issueCollector;
   private AWSServiceCatalogClient serviceCatalogClient;

   public ServiceCatalogClientValidator(IssueCollector issueCollector, EMRClusterConnection connection, AWSCredentialsProvider credentialsProvider) {
      this.credentialsProvider = credentialsProvider;
      this.region = connection.region == AwsRegion.OTHER ? connection.customRegion : connection.region.getId();
      this.issueCollector = issueCollector;
   }

   public void validateServiceCatalog(String productId) {
      try {
         this.serviceCatalogClient = (AWSServiceCatalogClient)((AWSServiceCatalogClientBuilder)((AWSServiceCatalogClientBuilder)AWSServiceCatalogClientBuilder.standard().withCredentials(this.credentialsProvider)).withRegion(this.region)).build();
         this.validateServiceCatalogProductExists(productId);
      } catch (AWSServiceCatalogException var3) {
         LOG.error("Unrecognized error when building Service Catalog client.", var3);
         this.issueCollector.add("connection.awsConfig.awsAccessKeyId", EMRErrors.EMR_0100);
         throw new EMRClusterConnectionVerifierException();
      }
   }

   public void validateServiceCatalogProductExists(String productId) {
      try {
         this.serviceCatalogClient.describeProduct((new DescribeProductRequest()).withId(productId));
      } catch (ResourceNotFoundException var3) {
         LOG.error("AWSServiceCatalogException productId doesn't exist", var3);
         this.issueCollector.add("connection.productId", EMRErrors.EMR_1600, productId);
      } catch (SdkClientException var4) {
         LOG.error("SdkClientException attempting to describe the product", var4);
         this.issueCollector.add("connection.productId", EMRErrors.EMR_1610, productId);
      }

   }

   public void shutdown() {
      if (this.serviceCatalogClient != null) {
         this.serviceCatalogClient.shutdown();
      }

   }
}
