package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.regex.Pattern;

public class PeriodicFilesRollModeFactory implements RollModeFactory {
   public String getTokenForPattern() {
      return "${PATTERN}";
   }

   public RollMode get(String fileName, String periodicPattern) {
      fileName = Paths.get(fileName).getFileName().toString();
      int tokenStart = fileName.indexOf(this.getTokenForPattern());
      int tokenEnd = tokenStart + this.getTokenForPattern().length();
      String preToken = fileName.substring(0, tokenStart);
      String postToken = fileName.substring(tokenEnd);
      String name = Pattern.quote(preToken) + periodicPattern + Pattern.quote(postToken);
      return new PeriodicRollMode(name);
   }

   private static class PeriodicRollMode implements RollMode {
      private String regexPattern;
      private PathMatcher fileMatcher;

      public PeriodicRollMode(String filePattern) {
         this.regexPattern = "regex:" + (String)Utils.checkNotNull(filePattern, "regexPattern");
         this.fileMatcher = FileSystems.getDefault().getPathMatcher(this.regexPattern);
      }

      public boolean isFirstAcceptable(String firstFileName) {
         return firstFileName == null || firstFileName.isEmpty() || this.fileMatcher.matches(Paths.get(firstFileName));
      }

      public String getLiveFileName() {
         return null;
      }

      public boolean isCurrentAcceptable(String currentName) {
         return this.fileMatcher.matches(Paths.get(currentName));
      }

      public boolean isFileRolled(LiveFile currentFile) throws IOException {
         DirectoryStream.Filter filter = new FileFilter(currentFile.getPath());
         DirectoryStream matches = Files.newDirectoryStream(currentFile.getPath().getParent(), filter);

         boolean var4;
         try {
            var4 = matches.iterator().hasNext();
         } catch (Throwable var7) {
            if (matches != null) {
               try {
                  matches.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (matches != null) {
            matches.close();
         }

         return var4;
      }

      public Comparator getComparator() {
         return new Comparator<Path>() {
            public int compare(Path o1, Path o2) {
               return o1.compareTo(o2);
            }
         };
      }

      public String getPattern() {
         return this.regexPattern;
      }

      public String toString() {
         return "PERIODIC_PATTERN";
      }

      private class FileFilter implements DirectoryStream.Filter<Path> {
         private final String currentFileName;

         public FileFilter(Path currentFile) {
            this.currentFileName = currentFile.getFileName().toString();
         }

         public boolean accept(Path entry) throws IOException {
            boolean accept = false;
            if (PeriodicRollMode.this.fileMatcher.matches(entry.getFileName())) {
               accept = entry.getFileName().toString().compareTo(this.currentFileName) > 0;
            }

            return accept;
         }
      }
   }
}
