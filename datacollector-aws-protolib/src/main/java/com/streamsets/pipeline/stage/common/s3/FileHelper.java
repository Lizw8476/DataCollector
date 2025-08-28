package com.streamsets.pipeline.stage.common.s3;

import com.amazonaws.event.ProgressListener;
import com.amazonaws.services.s3.model.CannedAccessControlList;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.ObjectTagging;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.amazonaws.services.s3.model.SSEAlgorithm;
import com.amazonaws.services.s3.model.Tag;
import com.amazonaws.services.s3.transfer.TransferManager;
import com.amazonaws.services.s3.transfer.Upload;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.s3.S3ACLType;
import com.streamsets.pipeline.stage.destination.s3.S3ConnectionTargetConfig;
import com.streamsets.pipeline.stage.destination.s3.S3TargetSSEConfigBean;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class FileHelper {
   private static final Logger LOG = LoggerFactory.getLogger(FileHelper.class);
   public static final String BUCKET = "bucket";
   public static final String OBJECT_KEY = "objectKey";
   public static final String RECORD_COUNT = "recordCount";
   protected static final Map S3_ACL_TYPE_TO_CANNED_ACCESS_CONTROL;
   private final TransferManager transferManager;
   protected final Target.Context context;
   protected final S3ConnectionTargetConfig s3Config;
   protected final S3TargetSSEConfigBean sseConfig;
   protected final Map tags;
   protected final ErrorRecordHandler errorRecordHandler;

   protected FileHelper(Target.Context context, S3ConnectionTargetConfig s3Config, S3TargetSSEConfigBean s3TargetSSEConfigBean, Map tags, TransferManager transferManager) {
      this.context = context;
      this.s3Config = s3Config;
      this.sseConfig = s3TargetSSEConfigBean;
      this.tags = tags;
      this.transferManager = transferManager;
      this.errorRecordHandler = new DefaultErrorRecordHandler(context);
   }

   public List handle(Iterator recordIterator) throws IOException, StageException {
      return this.handle(recordIterator, "", "");
   }

   public abstract List handle(Iterator var1, String var2, String var3) throws IOException, StageException;

   public ObjectMetadata getObjectMetadata() throws StageException {
      ObjectMetadata metadata = null;
      if (this.sseConfig.useSSE) {
         metadata = new ObjectMetadata();
         switch (this.sseConfig.encryption) {
            case S3:
               metadata.setSSEAlgorithm(SSEAlgorithm.AES256.getAlgorithm());
               break;
            case KMS:
               metadata.setSSEAlgorithm(SSEAlgorithm.KMS.getAlgorithm());
               metadata.setHeader("x-amz-server-side-encryption-aws-kms-key-id", this.sseConfig.kmsKeyId.get());
               String encryptionContext = this.sseConfig.resolveAndEncodeEncryptionContext();
               if (encryptionContext != null) {
                  metadata.setHeader("x-amz-server-side-encryption-context", encryptionContext);
               }
               break;
            case CUSTOMER:
               metadata.setSSECustomerAlgorithm(SSEAlgorithm.AES256.getAlgorithm());
               metadata.setHeader("x-amz-server-side-encryption-customer-key", this.sseConfig.customerKey.get());
               metadata.setHeader("x-amz-copy-source-server-side-encryption-customer-key-MD5", this.sseConfig.customerKeyMd5.get());
               break;
            default:
               throw new IllegalStateException(Utils.format("Unknown encryption option: ", new Object[]{this.sseConfig.encryption}));
         }
      }

      return metadata;
   }

   public Upload doUpload(String bucket, String fileName, InputStream is, ObjectMetadata metadata) {
      PutObjectRequest putObjectRequest = new PutObjectRequest(bucket, fileName, is, metadata);
      if (S3_ACL_TYPE_TO_CANNED_ACCESS_CONTROL.containsKey(this.s3Config.s3ACLType)) {
         putObjectRequest.withCannedAcl((CannedAccessControlList)S3_ACL_TYPE_TO_CANNED_ACCESS_CONTROL.get(this.s3Config.s3ACLType));
      }

      if (!this.tags.isEmpty()) {
         List tagsToAdd = new ArrayList();
         this.tags.forEach((key, value) -> {
            tagsToAdd.add(new Tag((String) key, (String) value));
         });
         putObjectRequest.setTagging(new ObjectTagging(tagsToAdd));
      }

      String object = bucket + this.s3Config.delimiter + fileName;
      Upload upload = this.transferManager.upload(putObjectRequest);
      upload.addProgressListener((ProgressListener) (progressEvent) -> {
         switch (progressEvent.getEventType()) {
            case TRANSFER_STARTED_EVENT:
               LOG.debug("Started uploading object {} into Amazon S3", object);
               break;
            case TRANSFER_COMPLETED_EVENT:
               LOG.debug("Completed uploading object {} into Amazon S3", object);
               break;
            case TRANSFER_FAILED_EVENT:
               LOG.debug("Failed uploading object {} into Amazon S3", object);
         }

      });
      return upload;
   }

   static {
      S3_ACL_TYPE_TO_CANNED_ACCESS_CONTROL = ImmutableMap.of(S3ACLType.BUCKET_OWNER_FULL_CONTROL, CannedAccessControlList.BucketOwnerFullControl);
   }
}
