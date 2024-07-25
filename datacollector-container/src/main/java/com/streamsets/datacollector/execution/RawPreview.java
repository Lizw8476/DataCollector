package com.streamsets.datacollector.execution;

public interface RawPreview {
   String getPreviewData();

   String getMimeType();
}
