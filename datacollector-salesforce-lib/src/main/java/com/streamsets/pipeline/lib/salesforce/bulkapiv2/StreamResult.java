package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

import java.io.InputStream;

public class StreamResult {
   public InputStream inputStream;
   public String locator;
   public int numberOfRecords;

   public StreamResult(InputStream inputStream, String locator, int numberOfRecords) {
      this.inputStream = inputStream;
      this.locator = locator;
      this.numberOfRecords = numberOfRecords;
   }

   public StreamResult(InputStream inputStream) {
      this(inputStream, null, 0);
   }
}
