package com.streamsets.datacollector.execution.preview.common;

import com.streamsets.datacollector.execution.RawPreview;

public class RawPreviewImpl implements RawPreview {
   private final String previewData;
   private final String mimeType;

   public RawPreviewImpl(String previewData, String mimeType) {
      this.previewData = previewData;
      this.mimeType = mimeType;
   }

   public String getPreviewData() {
      return this.previewData;
   }

   public String getMimeType() {
      return this.mimeType;
   }
}
