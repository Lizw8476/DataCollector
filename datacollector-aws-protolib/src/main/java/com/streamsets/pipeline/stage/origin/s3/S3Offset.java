package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;

public class S3Offset implements Serializable {
   private final String key;
   private final String eTag;
   private final String offset;
   private final String timestamp;
   static final String OFFSET_SEPARATOR = "::";
   private static final String ZERO = "0";

   S3Offset(String key, String offset, String eTag, String timestamp) {
      this.key = key;
      this.offset = offset;
      this.eTag = eTag;
      this.timestamp = timestamp;
   }

   S3Offset(S3Offset offset) {
      this.key = offset.getKey();
      this.offset = offset.getOffset();
      this.eTag = offset.geteTag();
      this.timestamp = offset.getTimestamp();
   }

   S3Offset(S3Offset offset, String offsetValue) {
      this.key = offset.getKey();
      this.offset = offsetValue;
      this.eTag = offset.geteTag();
      this.timestamp = offset.getTimestamp();
   }

   public String getKey() {
      return this.key;
   }

   String geteTag() {
      return this.eTag;
   }

   String getOffset() {
      return this.offset;
   }

   String getTimestamp() {
      return this.timestamp;
   }

   public String toString() {
      return this.key + "::" + this.offset.replaceAll("::", ":\\\\:") + "::" + this.eTag + "::" + this.timestamp;
   }

   static S3Offset fromString(String lastSourceOffset) throws StageException {
      if (lastSourceOffset != null) {
         String savedOffset = lastSourceOffset.replaceAll(":\\\\:", "::");
         String[] split = savedOffset.split("::");
         if (split.length == 5) {
            return new S3Offset(split[0], Utils.format("{}::{}", new Object[]{split[1], split[2]}), split[3], split[4]);
         } else if (split.length == 4) {
            return new S3Offset(split[0], split[1], split[2], split[3]);
         } else {
            throw new StageException(Errors.S3_SPOOLDIR_21, new Object[]{lastSourceOffset});
         }
      } else {
         return new S3Offset(null, "0", null, "0");
      }
   }

   public boolean representsFile() {
      return !this.getKey().equals("") || !this.getOffset().equals("0") || !this.geteTag().equals("") || !this.getTimestamp().equals("0");
   }
}
