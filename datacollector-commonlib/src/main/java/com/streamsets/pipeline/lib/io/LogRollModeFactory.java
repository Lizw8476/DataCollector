package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;
import java.nio.file.Path;
import java.util.Comparator;

public enum LogRollModeFactory implements RollModeFactory {
   REVERSE_COUNTER(ReverseCounterComparator.class, "regex:", "\\.[0-9]+$"),
   DATE_YYYY_MM(StringComparator.class, "regex:", "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)$"),
   DATE_YYYY_MM_DD(StringComparator.class, "regex:", "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)-[0-9]{2}$"),
   DATE_YYYY_MM_DD_HH(StringComparator.class, "regex:", "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)-[0-9]{2}-[0-9]{2}$"),
   DATE_YYYY_MM_DD_HH_MM(StringComparator.class, "regex:", "\\.[0-9]{4}-(01|02|03|04|05|06|07|09|10|11|12)-[0-9]{2}-[0-9]{2}-[0-9]{2}$"),
   DATE_YYYY_WW(StringComparator.class, "regex:", "\\.[0-9]{4}-[0-9]{2}$"),
   ALPHABETICAL(StringComparator.class, "glob:", ".*");

   private final String patternPrefix;
   private final String patternPostfix;
   private final Class comparatorClass;

   private LogRollModeFactory(Class comparatorClass, String patternPrefix, String patternPostfix) {
      this.comparatorClass = comparatorClass;
      this.patternPrefix = patternPrefix;
      this.patternPostfix = patternPostfix;
   }

   public String getTokenForPattern() {
      return "";
   }

   public RollMode get(String fileName, String periodicPattern) {
      return new LogRollMode(this.patternPrefix, this.patternPostfix, this.comparatorClass, fileName);
   }

   // $FF: synthetic method
   private static LogRollModeFactory[] $values() {
      return new LogRollModeFactory[]{REVERSE_COUNTER, DATE_YYYY_MM, DATE_YYYY_MM_DD, DATE_YYYY_MM_DD_HH, DATE_YYYY_MM_DD_HH_MM, DATE_YYYY_WW, ALPHABETICAL};
   }

   private class LogRollMode implements RollMode {
      private final String patternPrefix;
      private final String patternPostfix;
      private final Class comparatorClass;
      private final String liveFileName;

      private LogRollMode(String patternPrefix, String patternPostfix, Class comparatorClass, String liveFileName) {
         this.patternPrefix = patternPrefix;
         this.patternPostfix = patternPostfix;
         this.comparatorClass = comparatorClass;
         this.liveFileName = liveFileName;
      }

      public String getLiveFileName() {
         Utils.checkNotNull(this.liveFileName, "liveFileName");
         Utils.checkArgument(!this.liveFileName.isEmpty(), "liveFileName cannot be empty");
         return this.liveFileName;
      }

      public boolean isFirstAcceptable(String firstFileName) {
         Utils.checkNotNull(this.liveFileName, "liveFileName");
         return firstFileName == null || firstFileName.isEmpty() || firstFileName.startsWith(this.liveFileName + ".");
      }

      public boolean isCurrentAcceptable(String currentName) {
         return !this.liveFileName.equals(currentName);
      }

      public boolean isFileRolled(LiveFile currentFile) {
         return !this.liveFileName.equals(currentFile.getPath().getFileName().toString());
      }

      public Comparator getComparator() {
         try {
            Object obj = this.comparatorClass.newInstance();
            ((LiveFileNameSetter)obj).setName(this.liveFileName);
            return (Comparator)obj;
         } catch (Exception var2) {
            throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var2.toString()}), var2);
         }
      }

      public String getPattern() {
         return this.patternPrefix + this.liveFileName + this.patternPostfix;
      }

      public String toString() {
         return LogRollModeFactory.this.name();
      }

      // $FF: synthetic method
      LogRollMode(String x1, String x2, Class x3, String x4, Object x5) {
         this(x1, x2, x3, x4);
      }
   }

   static class ReverseCounterComparator implements Comparator<Path>, LiveFileNameSetter, Serializable {
      private int liveNameLength;

      public void setName(String liveFileName) {
         this.liveNameLength = liveFileName.length() + 1;
      }

      public int compare(Path o1, Path o2) {
         String rd1 = o1.getFileName().toString().substring(this.liveNameLength);
         String rd2 = o2.getFileName().toString().substring(this.liveNameLength);
         return Integer.parseInt(rd2) - Integer.parseInt(rd1);
      }
   }

   static class StringComparator implements Comparator<Path>, LiveFileNameSetter, Serializable {
      private int liveNameLength;

      public void setName(String liveFileName) {
         this.liveNameLength = liveFileName.length() + 1;
      }

      public int compare(Path o1, Path o2) {
         String rd1 = o1.getFileName().toString().substring(this.liveNameLength);
         String rd2 = o2.getFileName().toString().substring(this.liveNameLength);
         return rd1.compareTo(rd2);
      }
   }

   private interface LiveFileNameSetter {
      void setName(String var1);
   }
}
