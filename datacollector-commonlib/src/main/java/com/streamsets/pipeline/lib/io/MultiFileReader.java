package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MultiFileReader implements Closeable {
   private static final Logger LOG = LoggerFactory.getLogger(MultiFileReader.class);
   private static final long MAX_YIELD_TIME = (long)Integer.parseInt(System.getProperty("MultiFileReader.yield.ms", "500"));
   private final FileContextProvider fileContextProvider;
   private final List events;
   private boolean open;
   private boolean inPreviewMode;

   public MultiFileReader(List fileInfos, Charset charset, int maxLineLength, PostProcessingOptions postProcessing, String archiveDir, boolean globbing, int scanIntervalSecs, boolean allowForLateDirectoryCreation, boolean inPreviewMode) throws IOException {
      Utils.checkNotNull(fileInfos, "fileInfos");
      Utils.checkArgument(!fileInfos.isEmpty(), "fileInfos cannot be empty");
      Utils.checkNotNull(charset, "charset");
      Utils.checkArgument(maxLineLength > 1, "maxLineLength must be greater than one");
      Utils.checkNotNull(postProcessing, "postProcessing");
      Utils.checkArgument(postProcessing != PostProcessingOptions.ARCHIVE || archiveDir != null && !archiveDir.isEmpty(), "archiveDir cannot be empty if postProcessing is ARCHIVE");
      archiveDir = postProcessing == PostProcessingOptions.ARCHIVE ? archiveDir : null;
      this.inPreviewMode = inPreviewMode;
      this.events = new ArrayList(fileInfos.size() * 2);
      FileEventPublisher eventPublisher = new FileEventPublisher() {
         public void publish(FileEvent event) {
            MultiFileReader.this.events.add(event);
         }
      };
      this.fileContextProvider = (FileContextProvider)(globbing ? new GlobFileContextProvider(allowForLateDirectoryCreation, fileInfos, scanIntervalSecs, charset, maxLineLength, postProcessing, archiveDir, eventPublisher, inPreviewMode) : new ExactFileContextProvider(fileInfos, charset, maxLineLength, postProcessing, archiveDir, eventPublisher, inPreviewMode));
      this.open = true;
   }

   public void setOffsets(Map offsets) throws IOException {
      Utils.checkState(this.open, "Not open");
      this.fileContextProvider.setOffsets(offsets);
      this.events.clear();
   }

   public void purge() {
      this.fileContextProvider.purge();
   }

   public Map getOffsets() throws IOException {
      Utils.checkState(this.open, "Not open");
      return this.fileContextProvider.getOffsets();
   }

   public List getEvents() {
      return this.events;
   }

   private boolean isTimeout(long startTime, long maxWaitTimeMillis) {
      return System.currentTimeMillis() - startTime > maxWaitTimeMillis;
   }

   private long getRemainingWaitTime(long startTime, long maxWaitTimeMillis) {
      long remaining = maxWaitTimeMillis - (System.currentTimeMillis() - startTime);
      return remaining > 0L ? remaining : 0L;
   }

   public LiveFileChunk next(long waitMillis) {
      Utils.checkState(this.open, "Not open");
      waitMillis = waitMillis > 0L ? waitMillis : 0L;
      long startTime = System.currentTimeMillis();
      LiveFileChunk chunk = null;
      boolean exit = false;
      this.fileContextProvider.startNewLoop();

      while(true) {
         do {
            do {
               if (exit) {
                  return chunk;
               }

               if (!this.fileContextProvider.didFullLoop()) {
                  FileContext fileContext = this.fileContextProvider.next();

                  try {
                     LiveFileReader reader = fileContext.getReader();
                     if (reader != null) {
                        if (reader.hasNext()) {
                           chunk = reader.next(0L);
                           if (LOG.isTraceEnabled()) {
                              LOG.trace("next(): directory '{}', file '{}', offset '{}' got data '{}'", new Object[]{fileContext.getMultiFileInfo().getFileFullPath(), reader.getLiveFile(), reader.getOffset(), chunk != null});
                           }
                        } else if (LOG.isTraceEnabled()) {
                           LOG.trace("next(): directory '{}', file '{}', offset '{}' EOF reached", new Object[]{fileContext.getMultiFileInfo().getFileFullPath(), reader.getLiveFile(), reader.getOffset()});
                        }

                        fileContext.releaseReader(false);
                     } else if (LOG.isTraceEnabled()) {
                        LOG.trace("next(): directory '{}', no reader available", fileContext.getMultiFileInfo().getFileFullPath());
                     }
                  } catch (IOException var11) {
                     LOG.error("Error while reading file: {}", var11.toString(), var11);

                     try {
                        fileContext.releaseReader(true);
                     } catch (IOException var10) {
                        LOG.warn("Error while releasing reader in error: {}", var10.toString(), var10);
                     }
                  }
               }

               exit = chunk != null;
            } while(exit);
         } while(!this.fileContextProvider.didFullLoop());

         exit = this.isTimeout(startTime, waitMillis);
         if (!exit && LOG.isTraceEnabled()) {
            LOG.trace("next(): looped through all directories, yielding CPU");
         }

         exit = exit || !ThreadUtil.sleep(Math.min(this.getRemainingWaitTime(startTime, waitMillis), MAX_YIELD_TIME));
         this.fileContextProvider.startNewLoop();
      }
   }

   public Map getOffsetsLag(Map offsetMap) throws IOException {
      return this.fileContextProvider.getOffsetsLag(offsetMap);
   }

   public Map getPendingFiles() throws IOException {
      return this.fileContextProvider.getPendingFiles();
   }

   public void close() throws IOException {
      if (this.open) {
         this.open = false;
         this.fileContextProvider.close();
      }

   }
}
