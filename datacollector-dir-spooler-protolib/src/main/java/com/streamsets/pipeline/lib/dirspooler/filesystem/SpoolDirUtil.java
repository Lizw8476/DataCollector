package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.io.fileref.AbstractSpoolerFileRef;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpoolDirUtil {
   private static final Logger LOG = LoggerFactory.getLogger(SpoolDirUtil.class);
   private static final String SLASH = "/";
   private static final String ASTERISK = "*";
   private static final String ESCAPED_ASTERISK = "\\*";

   private SpoolDirUtil() {
   }

   public static boolean compareFiles(WrappedFileSystem fs, WrappedFile f1, WrappedFile f2) {
      if (!fs.exists(f2)) {
         return true;
      } else {
         try {
            long mtime1 = fs.getLastModifiedTime(f1);
            long mtime2 = fs.getLastModifiedTime(f2);
            long ctime1 = fs.getChangedTime(f1);
            long ctime2 = fs.getChangedTime(f2);
            long time1 = Math.max(mtime1, ctime1);
            long time2 = Math.max(mtime2, ctime2);
            int compares = Long.compare(time1, time2);
            if (compares != 0) {
               return compares > 0;
            }
         } catch (IOException var16) {
            LOG.error("Failed to get ctime: '{}'", f1.getFileName(), var16);
            return false;
         }

         return f1.getAbsolutePath().compareTo(f2.getAbsolutePath()) > 0;
      }
   }

   public static DataParser getParser(WrappedFileSystem fs, WrappedFile file, DataFormat dataFormat, DataParserFactory parserFactory, String offset, int wholeFileMaxObjectLen, ELEval rateLimitElEval, ELVars rateLimitElVars, String rateLimit) throws DataParserException, ELEvalException, IOException {
      DataParser parser;
      switch (dataFormat) {
         case WHOLE_FILE:
            FileRef fileRef = ((AbstractSpoolerFileRef.Builder)((AbstractSpoolerFileRef.Builder)((AbstractSpoolerFileRef.Builder)((AbstractSpoolerFileRef.Builder)fs.getFileRefBuilder().filePath(file.getAbsolutePath()).bufferSize(wholeFileMaxObjectLen)).rateLimit(FileRefUtil.evaluateAndGetRateLimit(rateLimitElEval, rateLimitElVars, rateLimit))).createMetrics(true)).totalSizeInBytes(file.getSize())).build();
            parser = parserFactory.getParser(file.getFileName(), file.getFileMetadata(), fileRef);
            break;
         case PARQUET:
            parser = parserFactory.getParser(file.getFileName(), new File(file.getAbsolutePath()), offset);
            break;
         default:
            parser = parserFactory.getParser(file.getFileName(), file.getInputStream(), offset);
      }

      return parser;
   }

   public static boolean isGlobPattern(String directory) {
      return directory.contains("*");
   }

   public static String truncateGlobPatternDirectory(String directory) {
      String[] absolutePath = directory.split("\\*");
      String truncatedString = absolutePath[0];
      if (lastCharacterIsAsterisk(truncatedString) != "/".toCharArray()[0]) {
         List subDirectories = Arrays.asList(truncatedString.split("/"));
         StringBuffer stringBuffer = new StringBuffer();
         stringBuffer.append(String.join("/", subDirectories.subList(0, subDirectories.size() - 1))).append("/");
         truncatedString = stringBuffer.toString();
      }

      LOG.debug(String.format("Checking existence of path: %s", truncatedString));
      return truncatedString;
   }

   private static char lastCharacterIsAsterisk(String truncatedString) {
      char[] charArray = truncatedString.toCharArray();
      return charArray[charArray.length - 1];
   }

   public static String getFilenameForOffsetFile(String absoluteFilename, String baseDir) {
      Utils.checkState(Paths.get(absoluteFilename).isAbsolute(), "Full filename is not absolute [" + absoluteFilename + "]");
      return isGlobPattern(baseDir) ? absoluteFilename : absoluteFilename.replaceFirst(baseDir + SpoolDirRunnable.FILE_SEPARATOR, "");
   }

   public static WrappedFile getFileFromOffsetFile(WrappedFileSystem fs, String baseDir, String filename) throws IOException {
      if (filename.equals("NULL_FILE_ID-48496481-5dc5-46ce-9c31-3ab3e034730c")) {
         return fs.getFile("NULL_FILE_ID-48496481-5dc5-46ce-9c31-3ab3e034730c");
      } else if (Paths.get(filename).isAbsolute()) {
         if (!isGlobPattern(baseDir)) {
            LOG.warn("Absolute filename [" + filename + "] requires a glob pattern [" + baseDir + "]");
            return fs.getFile(baseDir, filename);
         } else {
            return fs.getFile(filename);
         }
      } else {
         Utils.checkState(!isGlobPattern(baseDir), "Glob pattern [" + baseDir + "] is not supported with filename [" + filename + "]");
         return fs.getFile(baseDir, filename);
      }
   }
}
