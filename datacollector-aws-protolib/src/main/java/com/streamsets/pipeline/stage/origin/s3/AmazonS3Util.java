package com.streamsets.pipeline.stage.origin.s3;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.iterable.S3Objects;
import com.amazonaws.services.s3.model.CopyObjectRequest;
import com.amazonaws.services.s3.model.DeleteObjectRequest;
import com.amazonaws.services.s3.model.GetObjectRequest;
import com.amazonaws.services.s3.model.ListObjectsRequest;
import com.amazonaws.services.s3.model.ObjectListing;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.amazonaws.services.s3.model.SSECustomerKey;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.InterfaceAudience.Private;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.util.AntPathMatcher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeSet;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;

@Private
@Unstable
public class AmazonS3Util {
   public static final int BATCH_SIZE = 1000;

   private AmazonS3Util() {
   }

   static S3Summary getObjectNoWildcard(AmazonS3 s3Client, S3ConfigBean s3ConfigBean, S3Offset s3Offset, String key, PushSource.Context context) {
      S3Summary s3summary = new S3Summary(1);
      if (!"-1".equals(s3Offset.getOffset())) {
         s3summary.addObjectSummary(getObjectSummary(s3Client, s3ConfigBean.s3Config.bucket, key, context));
      }

      return s3summary;
   }

   static S3Summary listObjectsLexicographically(AmazonS3 s3Client, S3ConfigBean s3ConfigBean, AntPathMatcher pathMatcher, S3Offset s3Offset, int fetchSize, Stage.Context context) {
      S3Summary s3Summary = new S3Summary(fetchSize);
      if (fetchSize == 0) {
         return s3Summary;
      } else {
         ListObjectsRequest listObjectsRequest = new ListObjectsRequest();
         listObjectsRequest.setBucketName(s3ConfigBean.s3Config.bucket);
         listObjectsRequest.setPrefix(s3ConfigBean.s3Config.commonPrefix);
         listObjectsRequest.setMaxKeys(1000);
         if (s3Offset.getKey() != null) {
            if (!s3Offset.getKey().isEmpty() && parseOffset(s3Offset) != -1L) {
               S3ObjectSummary currentObjectSummary = getObjectSummary(s3Client, s3ConfigBean.s3Config.bucket, s3Offset.getKey(), context);
               s3Summary.addObjectSummary(currentObjectSummary);
            }

            listObjectsRequest.setMarker(s3Offset.getKey());
            if (s3Summary.getNumSummaries() == fetchSize) {
               return s3Summary;
            }
         }

         ObjectListing objectListing = s3Client.listObjects(listObjectsRequest);
         Long currentTime = Instant.now().toEpochMilli();

         while(true) {
            Iterator var10 = objectListing.getObjectSummaries().iterator();

            while(var10.hasNext()) {
               S3ObjectSummary s = (S3ObjectSummary)var10.next();
               String fullPrefix = s.getKey();
               String remainingPrefix = fullPrefix.substring(s3ConfigBean.s3Config.commonPrefix.length(), fullPrefix.length());
               if (!remainingPrefix.isEmpty() && pathMatcher.match(s3ConfigBean.s3FileConfig.prefixPattern, remainingPrefix)) {
                  if (hasProcessingDelayPassed(currentTime, s, s3ConfigBean.s3FileConfig.fileProcessingDelay)) {
                     s3Summary.addObjectSummary(s);
                     if (s3Summary.getNumSummaries() == fetchSize) {
                        return s3Summary;
                     }
                  } else {
                     s3Summary.setPendingFiles(true);
                  }
               }
            }

            if (!objectListing.isTruncated()) {
               return s3Summary;
            }

            objectListing = s3Client.listNextBatchOfObjects(objectListing);
         }
      }
   }

   static S3Summary listObjectsChronologically(AmazonS3 s3Client, S3ConfigBean s3ConfigBean, AntPathMatcher pathMatcher, S3Offset s3Offset, int fetchSize) {
      TreeSet treeSet = new TreeSet((o1, o2) -> {
         int result = o1.getLastModified().compareTo(o2.getLastModified());
         return result != 0 ? result : o1.getKey().compareTo(o2.getKey());
      });
      S3Objects s3ObjectSummaries = S3Objects.withPrefix(s3Client, s3ConfigBean.s3Config.bucket, s3ConfigBean.s3Config.commonPrefix);
      long currentTimestamp = Instant.now().toEpochMilli();
      S3Summary s3Summary = new S3Summary();
      Iterator var10 = s3ObjectSummaries.iterator();

      while(var10.hasNext()) {
         S3ObjectSummary s = (S3ObjectSummary)var10.next();
         String fullPrefix = s.getKey();
         String remainingPrefix = fullPrefix.substring(s3ConfigBean.s3Config.commonPrefix.length(), fullPrefix.length());
         if (!remainingPrefix.isEmpty()) {
            if (pathMatcher.match(s3ConfigBean.s3FileConfig.prefixPattern, remainingPrefix) && isEligible(s, s3Offset)) {
               if (hasProcessingDelayPassed(currentTimestamp, s, s3ConfigBean.s3FileConfig.fileProcessingDelay)) {
                  treeSet.add(s);
               } else {
                  s3Summary.setPendingFiles(true);
               }
            }

            if (treeSet.size() > fetchSize) {
               treeSet.pollLast();
            }
         }
      }

      s3Summary.setS3ObjectSummaries(new ArrayList(treeSet));
      return s3Summary;
   }

   private static boolean isEligible(S3ObjectSummary s, S3Offset s3Offset) {
      boolean isEligible = false;
      if (s.getLastModified().compareTo(new Date(Long.parseLong(s3Offset.getTimestamp()))) > 0) {
         isEligible = true;
      } else if (s.getLastModified().compareTo(new Date(Long.parseLong(s3Offset.getTimestamp()))) == 0) {
         if (s.getKey().compareTo(s3Offset.getKey()) > 0) {
            isEligible = true;
         } else if (s.getKey().compareTo(s3Offset.getKey()) == 0 && !"-1".equals(s3Offset.getOffset())) {
            isEligible = true;
         }
      }

      return isEligible;
   }

   private static boolean hasProcessingDelayPassed(Long currentTime, S3ObjectSummary s, int fileProcessingDelay) {
      return currentTime - s.getLastModified().toInstant().toEpochMilli() >= (long)fileProcessingDelay;
   }

   static void copy(AmazonS3 s3Client, String srcBucket, String sourceKey, String destBucket, String destKey, boolean isMove) {
      CopyObjectRequest cp = new CopyObjectRequest(srcBucket, sourceKey, destBucket, destKey);
      s3Client.copyObject(cp);
      if (isMove) {
         s3Client.deleteObject(new DeleteObjectRequest(srcBucket, sourceKey));
      }

   }

   static S3Object getObject(AmazonS3 s3Client, String bucket, String objectKey, boolean useSSE, CredentialValue customerKey, CredentialValue customerKeyMd5, Stage.Context context) throws StageException {
      GetObjectRequest getObjectRequest = new GetObjectRequest(bucket, objectKey);
      if (useSSE) {
         SSECustomerKey sseCustomerKey = new SSECustomerKey(customerKey.get());
         sseCustomerKey.setMd5(customerKeyMd5.get());
         getObjectRequest.setSSECustomerKey(sseCustomerKey);
      }

      return (S3Object)context.remoteIdleCall(() -> {
         return s3Client.getObject(getObjectRequest);
      }, (i) -> {
         return i == null;
      }, "Fetching S3 object", new Object[0]);
   }

   static Map getMetaData(S3Object s3Object) {
      Map metaDataMap = new HashMap();
      metaDataMap.put("Cache-Control", s3Object.getObjectMetadata().getCacheControl());
      metaDataMap.put("Content-Disposition", s3Object.getObjectMetadata().getContentDisposition());
      metaDataMap.put("Content-Encoding", s3Object.getObjectMetadata().getContentEncoding());
      metaDataMap.put("Content-Length", s3Object.getObjectMetadata().getContentLength());
      metaDataMap.put("Content-Range", s3Object.getObjectMetadata().getInstanceLength());
      metaDataMap.put("Content-MD5", s3Object.getObjectMetadata().getContentMD5());
      metaDataMap.put("Content-Type", s3Object.getObjectMetadata().getContentType());
      metaDataMap.put("Expires", s3Object.getObjectMetadata().getExpirationTime());
      metaDataMap.put("ETag", s3Object.getObjectMetadata().getETag());
      metaDataMap.put("Last-Modified", s3Object.getObjectMetadata().getLastModified());
      Map userMetaMap = s3Object.getObjectMetadata().getUserMetadata();
      if (userMetaMap != null) {
         Iterator var3 = userMetaMap.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry entry = (Map.Entry)var3.next();
            if (entry.getValue() != null) {
               metaDataMap.put((String)entry.getKey(), entry.getValue());
            }
         }
      }

      return metaDataMap;
   }

   static S3Object getObjectRange(AmazonS3 s3Client, String bucket, String objectKey, long range, boolean useSSE, CredentialValue customerKey, CredentialValue customerKeyMd5, Stage.Context context) throws StageException {
      GetObjectRequest getObjectRequest = (new GetObjectRequest(bucket, objectKey)).withRange(0L, range);
      if (useSSE) {
         SSECustomerKey sseCustomerKey = new SSECustomerKey(customerKey.get());
         sseCustomerKey.setMd5(customerKeyMd5.get());
         getObjectRequest.setSSECustomerKey(sseCustomerKey);
      }

      return (S3Object)context.remoteIdleCall(() -> {
         return s3Client.getObject(getObjectRequest);
      }, (i) -> {
         return i == null;
      }, "Fetching S3 object range", new Object[0]);
   }

   private static @NotNull S3ObjectSummary getObjectSummary(AmazonS3 s3Client, String bucket, String key, Stage.Context context) {
      S3Object currentObject = (S3Object)context.remoteIdleCall(() -> {
         return s3Client.getObject(bucket, key);
      }, (i) -> {
         return i == null;
      }, "Getting new object from S3", new Object[0]);
      S3ObjectSummary currentObjectSummary = new S3ObjectSummary();
      currentObjectSummary.setBucketName(currentObject.getBucketName());
      currentObjectSummary.setKey(currentObject.getKey());
      currentObjectSummary.setETag(currentObject.getObjectMetadata().getETag());
      currentObjectSummary.setSize(currentObject.getObjectMetadata().getContentLength());
      currentObjectSummary.setLastModified(currentObject.getObjectMetadata().getLastModified());
      currentObjectSummary.setStorageClass(currentObject.getObjectMetadata().getStorageClass());
      return currentObjectSummary;
   }

   static Long parseOffset(S3Offset s3Offset) {
      Long offset;
      if (s3Offset != null && s3Offset.getOffset().contains("::")) {
         offset = Long.valueOf(s3Offset.getOffset().split("::")[1]);
      } else if (isJSONOffset(s3Offset)) {
         offset = getFileName(s3Offset.getOffset()).equals(getFileName(s3Offset.getOffset())) ? getFileOffset(s3Offset.getOffset()) : 0L;
      } else {
         offset = Long.valueOf(s3Offset.getOffset());
      }

      return offset;
   }

   @VisibleForTesting
   static boolean isJSONOffset(S3Offset s3Offset) {
      return s3Offset.getOffset().contains("fileName") && s3Offset.getOffset().contains("fileOffset");
   }

   @VisibleForTesting
   static String getFileName(String offset) {
      JSONObject object = new JSONObject(offset);
      return object.get("fileName").toString();
   }

   @VisibleForTesting
   static long getFileOffset(String offset) {
      JSONObject object = new JSONObject(offset);
      return Long.valueOf(object.get("fileOffset").toString());
   }
}
