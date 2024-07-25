package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.PostProcessingOptions;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ExactFileContextProvider extends BaseFileContextProvider {
   private static final Logger LOG = LoggerFactory.getLogger(ExactFileContextProvider.class);
   private final Set fileKeys;

   public ExactFileContextProvider(List fileInfos, Charset charset, int maxLineLength, PostProcessingOptions postProcessing, String archiveDir, FileEventPublisher eventPublisher, boolean inPreviewMode) throws IOException {
      this.fileContexts = new ArrayList();
      this.fileKeys = new LinkedHashSet();
      Iterator var8 = fileInfos.iterator();

      while(var8.hasNext()) {
         MultiFileInfo dirInfo = (MultiFileInfo)var8.next();
         this.fileContexts.add(new FileContext(dirInfo, charset, maxLineLength, postProcessing, archiveDir, eventPublisher, inPreviewMode));
         if (this.fileKeys.contains(dirInfo.getFileKey())) {
            throw new IOException(Utils.format("File '{}' already specified, it cannot be added more than once", new Object[]{dirInfo.getFileKey()}));
         }

         this.fileKeys.add(dirInfo.getFileKey());
      }

      LOG.debug("Opening files: {}", this.getFileKeys());
   }

   private Set getFileKeys() {
      return this.fileKeys;
   }

   public void close() {
      LOG.debug("Closing files: {}", this.fileKeys);
      super.close();
   }
}
