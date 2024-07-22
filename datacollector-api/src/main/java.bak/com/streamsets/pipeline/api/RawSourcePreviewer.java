package com.streamsets.pipeline.api;

import java.io.InputStream;

public interface RawSourcePreviewer {
   InputStream preview(int var1);

   String getMimeType();

   void setMimeType(String var1);
}
