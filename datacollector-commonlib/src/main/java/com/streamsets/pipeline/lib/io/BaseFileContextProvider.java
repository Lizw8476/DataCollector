package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.FileContextProviderUtil;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BaseFileContextProvider implements FileContextProvider {
   private static final Logger LOG = LoggerFactory.getLogger(BaseFileContextProvider.class);
   protected List fileContexts;
   private int startingIdx = 0;
   private int currentIdx;
   private int loopIdx;

   BaseFileContextProvider() {
   }

   public void setOffsets(Map offsets) throws IOException {
      Utils.checkNotNull(offsets, "offsets");
      Iterator var2 = this.fileContexts.iterator();

      while(var2.hasNext()) {
         FileContext fileContext = (FileContext)var2.next();
         String offset = (String)offsets.get(fileContext.getMultiFileInfo().getFileKey());
         LiveFile file = null;
         long fileOffset = 0L;
         if (offset != null && !offset.isEmpty()) {
            file = FileContextProviderUtil.getRefreshedLiveFileFromFileOffset(offset);
            fileOffset = FileContextProviderUtil.getLongOffsetFromFileOffset(offset);
         }

         fileContext.setStartingCurrentFileName(file);
         fileContext.setStartingOffset(fileOffset);
         if (LOG.isTraceEnabled()) {
            LOG.trace("Setting offset: directory '{}', file '{}', offset '{}'", new Object[]{fileContext.getMultiFileInfo().getFileFullPath(), file, fileOffset});
         }
      }

      this.currentIdx = this.startingIdx;
   }

   public Map getOffsetsLag(Map offsetMap) throws IOException {
      Map offsetLagMap = new HashMap();
      Iterator var3 = this.fileContexts.iterator();

      while(var3.hasNext()) {
         FileContext fileContext = (FileContext)var3.next();
         String fileKey = fileContext.getMultiFileInfo().getFileKey();
         if (fileContext.hasReader() && offsetMap.containsKey(fileKey) && !((String)offsetMap.get(fileKey)).isEmpty()) {
            offsetLagMap.put(fileKey, FileContextProviderUtil.getOffsetLagForFile((String)offsetMap.get(fileKey)));
         }
      }

      return offsetLagMap;
   }

   public Map getPendingFiles() throws IOException {
      Map pendingFiles = new HashMap();
      Iterator var2 = this.fileContexts.iterator();

      while(var2.hasNext()) {
         FileContext context = (FileContext)var2.next();
         pendingFiles.put(context.getMultiFileInfo().getFileKey(), context.getPendingFiles());
      }

      return pendingFiles;
   }

   public Map getOffsets() throws IOException {
      Map map = new HashMap();
      Iterator var2 = this.fileContexts.iterator();

      while(var2.hasNext()) {
         FileContext fileContext = (FileContext)var2.next();
         LiveFile file;
         long fileOffset;
         if (!fileContext.hasReader()) {
            file = fileContext.getStartingCurrentFileName();
            fileOffset = fileContext.getStartingOffset();
         } else if (fileContext.getReader().hasNext()) {
            file = fileContext.getReader().getLiveFile();
            fileOffset = fileContext.getReader().getOffset();
         } else {
            file = fileContext.getReader().getLiveFile();
            fileOffset = Long.MAX_VALUE;
         }

         String offset = file == null ? "" : FileContextProviderUtil.createFileOffsetString(fileOffset, file);
         map.put(fileContext.getMultiFileInfo().getFileKey(), offset);
         if (LOG.isTraceEnabled()) {
            LOG.trace("Reporting offset: directory '{}', pattern: '{}', file '{}', offset '{}'", new Object[]{fileContext.getMultiFileInfo().getFileFullPath(), fileContext.getRollMode().getPattern(), file, fileOffset});
         }
      }

      this.startingIdx = this.getAndIncrementIdx();
      this.loopIdx = 0;
      return map;
   }

   public FileContext next() {
      ++this.loopIdx;
      return (FileContext)this.fileContexts.get(this.getAndIncrementIdx());
   }

   public boolean didFullLoop() {
      return this.loopIdx >= this.fileContexts.size();
   }

   public void startNewLoop() {
      LOG.trace("startNewLoop()");
      this.loopIdx = 0;
   }

   public void close() {
      Iterator var1 = this.fileContexts.iterator();

      while(var1.hasNext()) {
         FileContext fileContext = (FileContext)var1.next();
         fileContext.close();
      }

   }

   public void purge() {
   }

   private int getAndIncrementIdx() {
      int idx = this.currentIdx;
      this.incrementIdx();
      return idx;
   }

   private int incrementIdx() {
      this.currentIdx = this.fileContexts.isEmpty() ? 0 : (this.currentIdx + 1) % this.fileContexts.size();
      return this.currentIdx;
   }

   protected void resetCurrentAndStartingIdx() {
      this.currentIdx = 0;
      this.startingIdx = 0;
   }
}
