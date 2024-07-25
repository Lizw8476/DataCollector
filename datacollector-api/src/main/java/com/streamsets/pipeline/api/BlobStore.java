package com.streamsets.pipeline.api;

import java.util.Set;
import java.util.regex.Pattern;

public interface BlobStore {
   Pattern VALID_NAMESPACE_PATTERN = Pattern.compile("[A-Za-z0-9_-]+");
   Pattern VALID_ID_PATTERN = Pattern.compile("[A-Za-z0-9_.:-]+");

   void store(String var1, String var2, long var3, String var5) throws StageException;

   long latestVersion(String var1, String var2) throws StageException;

   boolean exists(String var1, String var2);

   boolean exists(String var1, String var2, long var3);

   Set allVersions(String var1, String var2);

   String retrieve(String var1, String var2, long var3) throws StageException;

   VersionedContent retrieveLatest(String var1, String var2) throws StageException;

   void delete(String var1, String var2, long var3) throws StageException;

   void deleteAllVersions(String var1, String var2) throws StageException;

   public interface VersionedContent {
      long version();

      String content();
   }
}
