package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.lib.io.fileref.AbstractSpoolerFileRef;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public interface WrappedFileSystem {
   boolean exists(WrappedFile var1);

   void delete(WrappedFile var1) throws IOException;

   void move(WrappedFile var1, WrappedFile var2) throws IOException;

   long getLastModifiedTime(WrappedFile var1) throws IOException;

   long getChangedTime(WrappedFile var1) throws IOException;

   boolean isDirectory(WrappedFile var1);

   void addFiles(WrappedFile var1, WrappedFile var2, List var3, boolean var4, boolean var5, int var6) throws IOException;

   void archiveFiles(WrappedFile var1, List var2, long var3) throws IOException;

   void addDirectory(WrappedFile var1, List var2) throws Exception;

   default List walkDirectory(WrappedFile dirPath, WrappedFile startingFile, boolean includeStartingFile, boolean useLastModified) {
      return new ArrayList();
   }

   void handleOldFiles(WrappedFile var1, WrappedFile var2, boolean var3, List var4) throws IOException;

   WrappedFile getFile(String var1) throws IOException;

   WrappedFile getFile(String var1, String var2) throws IOException;

   void mkdirs(WrappedFile var1) throws IOException;

   boolean patternMatches(String var1);

   Comparator getComparator(boolean var1);

   int compare(WrappedFile var1, WrappedFile var2, boolean var3);

   boolean findDirectoryPathCreationWatcher(List var1);

   AbstractSpoolerFileRef.Builder getFileRefBuilder();
}
