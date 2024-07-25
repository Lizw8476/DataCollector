package com.streamsets.datacollector.email;

import java.io.InputStream;

public class Attachment {
   private String filename;
   private InputStream inputStream;
   private String contentType;

   public Attachment(String filename, InputStream inputStream, String contentType) {
      this.filename = filename;
      this.inputStream = inputStream;
      this.contentType = contentType;
   }

   public String getFilename() {
      return this.filename;
   }

   public void setFilename(String filename) {
      this.filename = filename;
   }

   public InputStream getInputStream() {
      return this.inputStream;
   }

   public void setInputStream(InputStream inputStream) {
      this.inputStream = inputStream;
   }

   public String getContentType() {
      return this.contentType;
   }

   public void setContentType(String contentType) {
      this.contentType = contentType;
   }
}
