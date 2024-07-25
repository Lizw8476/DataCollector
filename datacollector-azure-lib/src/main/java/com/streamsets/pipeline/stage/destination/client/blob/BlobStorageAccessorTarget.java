package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.Target;
import java.util.List;

public interface BlobStorageAccessorTarget {
   Blob nextBlob(Target.Context var1);

   void init(Target.Context var1, List var2);
}
