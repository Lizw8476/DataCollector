package com.streamsets.pipeline.stage.destination.s3;

import com.amazonaws.services.s3.transfer.Upload;
import java.util.List;

public class UploadMetadata {
   private final Upload upload;
   private final String bucket;
   private final List records;
   private final List events;

   public UploadMetadata(Upload upload, String bucket, List records, List events) {
      this.upload = upload;
      this.bucket = bucket;
      this.records = records;
      this.events = events;
   }

   public Upload getUpload() {
      return this.upload;
   }

   public String getBucket() {
      return this.bucket;
   }

   public List getRecords() {
      return this.records;
   }

   public List getEvents() {
      return this.events;
   }
}
