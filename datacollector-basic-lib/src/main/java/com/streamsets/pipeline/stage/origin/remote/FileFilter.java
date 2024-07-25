package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.schmizz.sshj.sftp.RemoteResourceFilter;
import net.schmizz.sshj.sftp.RemoteResourceInfo;
import org.apache.commons.vfs2.FileSelectInfo;
import org.apache.commons.vfs2.FileSelector;
import org.apache.commons.vfs2.FileType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class FileFilter implements RemoteResourceFilter, FileSelector {
   private static final Logger LOG = LoggerFactory.getLogger(FileFilter.class);
   private static final char[] ILLEGAL_CHARS = new char[]{'/', '~'};
   protected final Pattern regex;

   FileFilter(FilePatternMode filePatternMode, String filePattern) {
      if (filePatternMode == FilePatternMode.GLOB) {
         filePattern = globToRegex(filePattern);
      }

      LOG.debug("Using regex: {}", filePattern);
      this.regex = Pattern.compile(filePattern);
   }

   public boolean accept(RemoteResourceInfo resource) {
      if (resource.isDirectory()) {
         return true;
      } else {
         if (resource.isRegularFile()) {
            Matcher matcher = this.regex.matcher(resource.getName());
            if (matcher.matches()) {
               return true;
            }
         }

         LOG.trace("{} was not accepted", resource.getPath());
         return false;
      }
   }

   public boolean includeFile(FileSelectInfo fileInfo) throws Exception {
      if (fileInfo.getFile().getType() == FileType.FILE) {
         Matcher matcher = this.regex.matcher(fileInfo.getFile().getName().getBaseName());
         if (matcher.matches()) {
            return true;
         }
      }

      LOG.trace("{} was not included", fileInfo.getFile().getName().getPath());
      return false;
   }

   public boolean traverseDescendents(FileSelectInfo fileInfo) {
      return true;
   }

   private static void checkIllegalChars(String glob) {
      List errors = new LinkedList();
      if (glob.charAt(0) == '.') {
         errors.add("character '.' cannot be the first char in glob pattern");
      }

      char[] var2 = ILLEGAL_CHARS;
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         Character character = var2[var4];

         for(int index = glob.indexOf(character); index >= 0; index = glob.indexOf(character, index + 1)) {
            errors.add(Utils.format("character '{}' at position {}", new Object[]{character, index + 1}));
         }
      }

      if (!errors.isEmpty()) {
         throw new IllegalArgumentException("Invalid character(s) in file glob: " + String.join(", ", errors));
      }
   }

   private static String globToRegex(String glob) {
      checkIllegalChars(glob);
      glob = glob.replace(".", "\\.");
      glob = glob.replace("*", ".+");
      glob = glob.replace("?", ".{1}+");
      return glob;
   }

   public Pattern getRegex() {
      return this.regex;
   }

   public String toString() {
      return "FileFilter{regex=" + this.regex.toString() + '}';
   }
}
