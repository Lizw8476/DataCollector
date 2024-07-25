package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.config.FileRollMode;

public class MultiFileInfo {
   private final String tag;
   private final String fileFullPath;
   private final FileRollMode fileRollMode;
   private final String pattern;
   private final String firstFile;
   private final MultiFileInfo source;
   private final String multiLineMainLinePatter;

   public MultiFileInfo(String tag, String fileFullPath, FileRollMode fileRollMode, String pattern, String firstFile, String multiLineMainLinePatter) {
      this.tag = tag;
      this.fileFullPath = fileFullPath;
      this.fileRollMode = fileRollMode;
      this.pattern = pattern;
      this.firstFile = firstFile;
      this.multiLineMainLinePatter = multiLineMainLinePatter;
      this.source = null;
   }

   public MultiFileInfo(MultiFileInfo source, String resolvedPath) {
      this.tag = source.getTag();
      this.fileFullPath = resolvedPath;
      this.fileRollMode = source.getFileRollMode();
      this.pattern = source.getPattern();
      this.firstFile = source.getFirstFile();
      this.multiLineMainLinePatter = source.getMultiLineMainLinePatter();
      this.source = source;
   }

   public MultiFileInfo getSource() {
      return this.source;
   }

   public String getFileKey() {
      return this.getFileFullPath() + "||" + this.getPattern();
   }

   public String getTag() {
      return this.tag;
   }

   public String getFileFullPath() {
      return this.fileFullPath;
   }

   public FileRollMode getFileRollMode() {
      return this.fileRollMode;
   }

   public String getPattern() {
      return this.pattern;
   }

   public String getFirstFile() {
      return this.firstFile;
   }

   public String getMultiLineMainLinePatter() {
      return this.multiLineMainLinePatter;
   }
}
