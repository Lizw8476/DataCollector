package com.streamsets.pipeline.lib.io;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;

public class WildcardFilter implements DirectoryStream.Filter<Path> {
   private PathMatcher fileMatcher;

   private WildcardFilter(String pattern) {
      this.fileMatcher = FileSystems.getDefault().getPathMatcher(pattern);
   }

   public static DirectoryStream.Filter createGlob(String glob) {
      return new WildcardFilter("glob:" + glob);
   }

   public static DirectoryStream.Filter createRegex(String regex) {
      return new WildcardFilter("regex:" + regex);
   }

   public boolean accept(Path entry) throws IOException {
      return this.fileMatcher.matches(entry.getFileName());
   }
}
