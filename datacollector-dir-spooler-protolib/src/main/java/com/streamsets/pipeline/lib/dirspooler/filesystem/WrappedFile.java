package com.streamsets.pipeline.lib.dirspooler.filesystem;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

public interface WrappedFile {
   boolean isAbsolute();

   String getAbsolutePath();

   String getFileName();

   String getParent();

   long getSize() throws IOException;

   InputStream getInputStream() throws IOException;

   Map getFileMetadata() throws IOException;

   Map getCustomMetadata();

   boolean canRead() throws IOException;
}
