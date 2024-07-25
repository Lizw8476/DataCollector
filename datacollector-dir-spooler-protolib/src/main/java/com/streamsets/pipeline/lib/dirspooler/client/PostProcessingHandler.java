package com.streamsets.pipeline.lib.dirspooler.client;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.offset.SpoolerOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PostProcessingHandler {
   private static final Logger LOG = LoggerFactory.getLogger(PostProcessingHandler.class);
   private final PushSource.Context context;
   private final ClientAccessor clientAccessor;
   private final PostProcessingConfigs postProcessingConfigs;
   private final ErrorProcessingConfigs errorProcessingConfigs;

   PostProcessingHandler(PushSource.Context context, ClientAccessor accessor, PostProcessingConfigs postProcessingConfigs, ErrorProcessingConfigs errorProcessingConfigs) {
      this.context = context;
      this.clientAccessor = accessor;
      this.postProcessingConfigs = postProcessingConfigs;
      this.errorProcessingConfigs = errorProcessingConfigs;
   }

   public void processObject(PostProcessingOptions options, String objectKey, String newObjectLocation, String newObjectPrefix, ArchivingOption archivingOption) {
      switch (options) {
         case NONE:
            break;
         case DELETE:
            this.clientAccessor.deleteObject(objectKey);
            break;
         case ARCHIVE:
            this.clientAccessor.archiveObject(objectKey, newObjectLocation, newObjectPrefix, archivingOption);
            break;
         default:
            throw new IllegalStateException("Invalid post-processing option : " + options.getLabel());
      }

   }

   public boolean handlePostProcessing(SpoolerOffset offset) {
      try {
         if (!this.postProcessingConfigs.getPostProcessingOption().equals(PostProcessingOptions.NONE) && offset.isValid() && offset.isProcessed() && !offset.isPostProcessed()) {
            LOG.debug("Post-processing object with key {}", offset.getKey());
            boolean objectExists = (Boolean)this.context.remoteIdleCall(() -> {
               return this.clientAccessor.objectExists(offset.getKey());
            }, (i) -> {
               return !i;
            }, "Check if object {} exists in '{}'", new Object[]{offset.getKey(), this.clientAccessor.getClientLocation()});
            if (objectExists) {
               String currentETag = this.clientAccessor.getETag(offset.getKey());
               if (currentETag.equals(offset.getETag())) {
                  this.processObject(this.postProcessingConfigs.getPostProcessingOption(), offset.getKey(), this.postProcessingConfigs.getNewLocation(), this.postProcessingConfigs.getNewPrefix(), this.postProcessingConfigs.getArchivingOption());
               }

               offset.setPostProcessed(true);
            }
         }
      } catch (Exception var4) {
         throw new StageException(Errors.SPOOLDIR_109, new Object[]{var4.toString(), var4});
      }

      return offset.isPostProcessed();
   }

   public boolean handleErrorProcessing(SpoolerOffset offset) {
      try {
         if (!this.errorProcessingConfigs.getErrorHandlingOption().equals(PostProcessingOptions.NONE) && offset.isValid() && !offset.isPostProcessed()) {
            this.processObject(this.errorProcessingConfigs.getErrorHandlingOption(), offset.getKey(), this.errorProcessingConfigs.getNewLocation(), this.errorProcessingConfigs.getNewPrefix(), this.errorProcessingConfigs.getArchivingOption());
            offset.setPostProcessed(true);
         }
      } catch (Exception var3) {
         throw new StageException(Errors.SPOOLDIR_110, new Object[]{var3.toString(), var3});
      }

      return offset.isPostProcessed();
   }
}
