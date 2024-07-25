package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import java.util.function.BiFunction;

public enum BlobType implements Label {
   BLOCK("Block", BlobStorageAccessorTargetFactory::createBlockBlobStorageAccessorTarget),
   APPEND("Append", BlobStorageAccessorTargetFactory::createAppendBlobStorageAccessorTarget),
   PAGE("Page", BlobStorageAccessorTargetFactory::createPageBlobStorageAccessorTarget);

   private final String label;
   private final BlobStorageAccessorTargetCreator creator;

   private BlobType(String label, BlobStorageAccessorTargetCreator creator) {
      this.label = label;
      this.creator = creator;
   }

   public String getLabel() {
      return this.label;
   }

   public BlobStorageAccessorTarget createBlobStorageAccessorTarget(BlobStorageTargetConfigBean config, BlobStorageAccessor blobStorageAccessor) {
      return (BlobStorageAccessorTarget)this.creator.apply(config, blobStorageAccessor);
   }

   // $FF: synthetic method
   private static BlobType[] $values() {
      return new BlobType[]{BLOCK, APPEND, PAGE};
   }

   interface BlobStorageAccessorTargetCreator extends BiFunction {
   }
}
