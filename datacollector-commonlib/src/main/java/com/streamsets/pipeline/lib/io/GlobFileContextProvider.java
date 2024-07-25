package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.FileRollMode;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.util.GlobFilePathUtil;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GlobFileContextProvider extends BaseFileContextProvider {
   private static final Logger LOG = LoggerFactory.getLogger(GlobFileContextProvider.class);
   private final List globFileInfos = new CopyOnWriteArrayList();
   private final Charset charset;
   private final int maxLineLength;
   private final PostProcessingOptions postProcessing;
   private final String archiveDir;
   private final FileEventPublisher eventPublisher;
   private int scanIntervalSecs;
   private boolean inPreviewMode;
   private boolean allowForLateDirectoryCreation;
   private Map nonExistingPaths = new HashMap();
   private ScheduledExecutorService executor;
   private DirectoryPathCreationWatcher directoryWatcher = null;
   private Map fileToGlobFile = new HashMap();

   public GlobFileContextProvider(boolean allowForLateDirectoryCreation, List fileInfos, int scanIntervalSecs, Charset charset, int maxLineLength, PostProcessingOptions postProcessing, String archiveDir, FileEventPublisher eventPublisher, boolean inPreviewMode) throws IOException {
      this.fileContexts = new ArrayList();
      this.allowForLateDirectoryCreation = allowForLateDirectoryCreation;
      this.scanIntervalSecs = scanIntervalSecs;
      this.charset = charset;
      this.maxLineLength = maxLineLength;
      this.postProcessing = postProcessing;
      this.archiveDir = archiveDir;
      this.eventPublisher = eventPublisher;
      this.inPreviewMode = inPreviewMode;
      this.executor = scanIntervalSecs == 0 ? null : new SafeScheduledExecutorService(fileInfos.size() / 3 + 1, "File Finder");
      Iterator var10 = fileInfos.iterator();

      while(var10.hasNext()) {
         MultiFileInfo fileInfo = (MultiFileInfo)var10.next();
         if (!this.checkForNonExistingPath(fileInfo)) {
            this.addToContextOrGlobFileInfo(fileInfo);
         }
      }

      if (allowForLateDirectoryCreation && !this.nonExistingPaths.isEmpty()) {
         this.directoryWatcher = new DirectoryPathCreationWatcher(this.nonExistingPaths.keySet(), this.scanIntervalSecs);
      }

      LOG.debug("Created");
   }

   private void addToContextOrGlobFileInfo(MultiFileInfo fileInfo) throws IOException {
      if (fileInfo.getFileRollMode() == FileRollMode.PATTERN && !GlobFilePathUtil.hasGlobWildcard(fileInfo.getFileFullPath().replaceAll("\\$\\{PATTERN\\}", ""))) {
         this.fileContexts.add(new FileContext(fileInfo, this.charset, this.maxLineLength, this.postProcessing, this.archiveDir, this.eventPublisher, this.inPreviewMode));
      } else {
         this.globFileInfos.add(new GlobFileInfo(fileInfo, this.scanIntervalSecs == 0 ? null : this.executor, this.scanIntervalSecs));
      }

   }

   private boolean checkForNonExistingPath(MultiFileInfo multiFileInfo) throws IOException {
      Path pathToSearchFor = GlobFilePathUtil.getPivotPath(Paths.get(multiFileInfo.getFileFullPath()).getParent());
      boolean exists = Files.exists(pathToSearchFor, new LinkOption[0]);
      if (!exists) {
         if (!this.allowForLateDirectoryCreation) {
            throw new IOException(Utils.format("Path does not exist:{}", new Object[]{pathToSearchFor}));
         } else {
            this.nonExistingPaths.put(pathToSearchFor, multiFileInfo);
            return true;
         }
      } else {
         return false;
      }
   }

   private void findCreatedDirectories() throws IOException {
      if (this.allowForLateDirectoryCreation && !this.nonExistingPaths.isEmpty()) {
         Iterator var1 = this.directoryWatcher.find().iterator();

         while(var1.hasNext()) {
            Path foundPath = (Path)var1.next();
            MultiFileInfo fileInfo = (MultiFileInfo)this.nonExistingPaths.get(foundPath);
            this.addToContextOrGlobFileInfo(fileInfo);
            this.nonExistingPaths.remove(foundPath);
            LOG.debug("Found Path '{}'", foundPath);
         }
      }

   }

   private void findNewFileContexts() throws IOException {
      Iterator iterator = this.globFileInfos.iterator();

      while(iterator.hasNext()) {
         GlobFileInfo globfileInfo = (GlobFileInfo)iterator.next();
         Set found = globfileInfo.find();
         Iterator var4 = found.iterator();

         while(var4.hasNext()) {
            Path path = (Path)var4.next();
            FileContext fileContext = new FileContext(globfileInfo.getFileInfo(path), this.charset, this.maxLineLength, this.postProcessing, this.archiveDir, this.eventPublisher, this.inPreviewMode);
            this.fileContexts.add(fileContext);
            this.fileToGlobFile.put(fileContext, globfileInfo);
            LOG.debug("Found '{}'", fileContext);
         }
      }

   }

   public void purge() {
      Iterator iterator = this.fileContexts.iterator();
      boolean purgedAtLeastOne = false;

      while(iterator.hasNext()) {
         FileContext fileContext = (FileContext)iterator.next();
         if (!fileContext.isActive()) {
            fileContext.close();
            iterator.remove();
            if (this.fileToGlobFile.containsKey(fileContext)) {
               ((GlobFileInfo)this.fileToGlobFile.get(fileContext)).forget(fileContext.getMultiFileInfo());
            }

            LOG.debug("Removed '{}'", fileContext);
            purgedAtLeastOne = true;
         }
      }

      if (purgedAtLeastOne) {
         this.resetCurrentAndStartingIdx();
         this.startNewLoop();
      }

   }

   public void setOffsets(Map offsets) throws IOException {
      Utils.checkNotNull(offsets, "offsets");
      LOG.trace("setOffsets()");
      this.findCreatedDirectories();
      this.findNewFileContexts();
      this.purge();
      super.setOffsets(offsets);
      this.startNewLoop();
   }

   public void close() {
      LOG.debug("Closed");
      if (this.executor != null) {
         this.executor.shutdownNow();
      }

      if (this.directoryWatcher != null) {
         this.directoryWatcher.close();
      }

      Iterator var1 = this.globFileInfos.iterator();

      while(var1.hasNext()) {
         GlobFileInfo globFileInfo = (GlobFileInfo)var1.next();

         try {
            globFileInfo.close();
         } catch (IOException var4) {
            LOG.warn("Could not close '{}': {}", new Object[]{globFileInfo, var4.toString(), var4});
         }
      }

      super.close();
   }

   private static class GlobFileInfo implements Closeable {
      private final MultiFileInfo globFileInfo;
      private final FileFinder fileFinder;
      private final Path finderPath;

      public GlobFileInfo(MultiFileInfo globFileInfo, ScheduledExecutorService executor, int scanIntervalSecs) {
         this.globFileInfo = globFileInfo;
         this.finderPath = globFileInfo.getFileRollMode() == FileRollMode.PATTERN ? Paths.get(globFileInfo.getFileFullPath()).getParent() : Paths.get(globFileInfo.getFileFullPath());
         FileFilterOption filterOption = globFileInfo.getFileRollMode() == FileRollMode.PATTERN ? FileFilterOption.FILTER_DIRECTORIES_ONLY : FileFilterOption.FILTER_REGULAR_FILES_ONLY;
         this.fileFinder = (FileFinder)(scanIntervalSecs == 0 ? new SynchronousFileFinder(this.finderPath, filterOption) : new AsynchronousFileFinder(this.finderPath, scanIntervalSecs, executor, filterOption));
      }

      public MultiFileInfo getFileInfo(Path path) {
         return this.globFileInfo.getFileRollMode() == FileRollMode.PATTERN ? new MultiFileInfo(this.globFileInfo, path.toString() + File.separatorChar + Paths.get(this.globFileInfo.getFileFullPath()).getFileName()) : new MultiFileInfo(this.globFileInfo, path.toString());
      }

      public Set find() throws IOException {
         return this.fileFinder.find();
      }

      public boolean forget(MultiFileInfo multiFileInfo) {
         return multiFileInfo.getFileRollMode() == FileRollMode.PATTERN ? this.fileFinder.forget(Paths.get(multiFileInfo.getFileFullPath()).getParent()) : this.fileFinder.forget(Paths.get(multiFileInfo.getFileFullPath()));
      }

      public void close() throws IOException {
         this.fileFinder.close();
      }

      public String toString() {
         return Utils.format("GlobFileInfo [finderPath='{}']", new Object[]{this.finderPath});
      }
   }
}
