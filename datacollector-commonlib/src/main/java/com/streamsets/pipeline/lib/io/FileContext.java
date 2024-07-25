package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FileContext {
   private static final Logger LOG = LoggerFactory.getLogger(FileContext.class);
   private final MultiFileInfo multiFileInfo;
   private final LiveDirectoryScanner scanner;
   private final Charset charset;
   private final int maxLineLength;
   private final PostProcessingOptions postProcessing;
   private final String archiveDir;
   private final FileEventPublisher eventPublisher;
   private LiveFile currentFile;
   private LiveFileReader reader;
   private LiveFile startingCurrentFileName;
   private long startingOffset;
   private RollMode rollMode;
   private final Path dir;
   private boolean open = true;
   private boolean inPreviewMode;

   public FileContext(MultiFileInfo multiFileInfo, Charset charset, int maxLineLength, PostProcessingOptions postProcessing, String archiveDir, FileEventPublisher eventPublisher, boolean inPreviewMode) throws IOException {
      this.multiFileInfo = multiFileInfo;
      this.charset = charset;
      this.maxLineLength = maxLineLength;
      this.postProcessing = postProcessing;
      this.archiveDir = archiveDir;
      this.eventPublisher = eventPublisher;
      Path fullPath = Paths.get(multiFileInfo.getFileFullPath());
      this.dir = fullPath.getParent();
      Path name = fullPath.getFileName();
      this.rollMode = multiFileInfo.getFileRollMode().createRollMode(name.toString(), multiFileInfo.getPattern());
      this.scanner = new LiveDirectoryScanner(this.dir.toString(), multiFileInfo.getFirstFile(), this.getRollMode());
      this.inPreviewMode = inPreviewMode;
   }

   public String toString() {
      return Utils.format("FileContext[path={} rollMode={}]", new Object[]{this.multiFileInfo.getFileFullPath(), this.rollMode});
   }

   public long getPendingFiles() throws IOException {
      return this.scanner.getPendingFiles(this.currentFile);
   }

   public boolean hasReader() {
      Utils.checkState(this.open, "FileContext is closed");
      return this.reader != null;
   }

   public boolean isActive() {
      return Files.exists(this.dir, new LinkOption[0]);
   }

   public void close() {
      if (this.open && this.reader != null) {
         this.open = false;

         try {
            this.reader.close();
         } catch (IOException var5) {
            LOG.warn("Could not close '{}' file property: {}", new Object[]{this.reader.getLiveFile(), var5.toString(), var5});
         } finally {
            this.reader = null;
         }
      }

   }

   public LiveFileReader getReader() throws IOException {
      Utils.checkState(this.open, "FileContext is closed");
      if (this.reader == null) {
         this.currentFile = this.getStartingCurrentFileName();
         long fileOffset = this.getStartingOffset();
         boolean needsToScan = this.currentFile == null || fileOffset == Long.MAX_VALUE;
         if (needsToScan) {
            if (this.currentFile != null) {
               this.currentFile = this.currentFile.refresh();
            }

            this.currentFile = this.scanner.scan(this.currentFile);
            fileOffset = 0L;
         }

         if (this.currentFile != null) {
            this.reader = new SingleLineLiveFileReader(this.getRollMode(), this.getMultiFileInfo().getTag(), this.currentFile, this.charset, fileOffset, this.maxLineLength);
            if (!this.multiFileInfo.getMultiLineMainLinePatter().isEmpty()) {
               this.reader = new MultiLineLiveFileReader(this.getMultiFileInfo().getTag(), this.reader, Pattern.compile(this.multiFileInfo.getMultiLineMainLinePatter()));
            }

            if (fileOffset == 0L) {
               this.eventPublisher.publish(new FileEvent(this.currentFile, FileEvent.Action.START));
            }
         }
      }

      return this.reader;
   }

   public void releaseReader(boolean inErrorDiscardReader) throws IOException {
      Utils.checkState(this.open, "FileContext is closed");

      boolean hasNext;
      try {
         hasNext = this.reader != null && this.reader.hasNext();
      } catch (IOException var9) {
         IOUtils.closeQuietly(this.reader);
         this.reader = null;
         hasNext = false;
      }

      boolean doneWithFile = !hasNext || inErrorDiscardReader;
      if (doneWithFile) {
         IOUtils.closeQuietly(this.reader);
         this.reader = null;
         this.setStartingCurrentFileName(this.currentFile);
         this.setStartingOffset(Long.MAX_VALUE);
         if (this.currentFile == null) {
            return;
         }

         LiveFile file = this.currentFile.refresh();
         if (inErrorDiscardReader) {
            LOG.warn("Processing file '{}' produced an error, skipping '{}' post processing on that file", file, this.postProcessing);
            this.eventPublisher.publish(new FileEvent(file, FileEvent.Action.ERROR));
         } else {
            this.eventPublisher.publish(new FileEvent(file, FileEvent.Action.END));
            switch (this.postProcessing) {
               case NONE:
                  LOG.debug("File '{}' processing completed, post processing action 'NONE'", file);
                  break;
               case DELETE:
                  if (!this.inPreviewMode) {
                     try {
                        Files.delete(file.getPath());
                        LOG.debug("File '{}' processing completed, post processing action 'DELETED'", file);
                     } catch (IOException var8) {
                        throw new IOException(Utils.format("Could not delete '{}': {}", new Object[]{file, var8.toString()}), var8);
                     }
                  }
                  break;
               case ARCHIVE:
                  if (!this.inPreviewMode) {
                     Path fileArchive = Paths.get(this.archiveDir, file.getPath().toString());
                     if (fileArchive == null) {
                        throw new IOException("Could not find archive file");
                     }

                     try {
                        Files.createDirectories(fileArchive.getParent());
                        Files.move(file.getPath(), fileArchive);
                        LOG.debug("File '{}' processing completed, post processing action 'ARCHIVED' as", file);
                     } catch (IOException var7) {
                        throw new IOException(Utils.format("Could not archive '{}': {}", new Object[]{file, var7.toString()}), var7);
                     }
                  }
            }
         }
      } else {
         this.setStartingCurrentFileName(this.currentFile);
         this.setStartingOffset(this.getReader().getOffset());
      }

   }

   public MultiFileInfo getMultiFileInfo() {
      return this.multiFileInfo;
   }

   public LiveFile getStartingCurrentFileName() {
      Utils.checkState(this.open, "FileContext is closed");
      return this.startingCurrentFileName;
   }

   public long getStartingOffset() {
      Utils.checkState(this.open, "FileContext is closed");
      return this.startingOffset;
   }

   public RollMode getRollMode() {
      Utils.checkState(this.open, "FileContext is closed");
      return this.rollMode;
   }

   public void setStartingCurrentFileName(LiveFile startingCurrentFileName) {
      Utils.checkState(this.open, "FileContext is closed");
      this.startingCurrentFileName = startingCurrentFileName;
   }

   public void setStartingOffset(long startingOffset) {
      Utils.checkState(this.open, "FileContext is closed");
      this.startingOffset = startingOffset;
   }
}
