package com.streamsets.datacollector.bundles.content;

import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.bundles.BundleContentGenerator;
import com.streamsets.datacollector.bundles.BundleContentGeneratorDef;
import com.streamsets.datacollector.bundles.BundleContext;
import com.streamsets.datacollector.bundles.BundleWriter;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.util.Iterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@BundleContentGeneratorDef(
   name = "Blob Store",
   description = "Internal blob store with various data provided by Control Hub.",
   version = 1,
   enabledByDefault = true
)
public class BlobStoreContentGenerator implements BundleContentGenerator {
   private static final Logger LOG = LoggerFactory.getLogger(BlobStoreContentGenerator.class);

   public void generateContent(BundleContext context, BundleWriter writer) throws IOException {
      BlobStoreTask blobStore = context.getBlobStore();
      Iterator var4 = blobStore.listNamespaces().iterator();

      while(var4.hasNext()) {
         String namespace = (String)var4.next();
         Iterator var6 = blobStore.listObjects(namespace).iterator();

         while(var6.hasNext()) {
            String objectId = (String)var6.next();

            for(Iterator var8 = blobStore.allVersions(namespace, objectId).iterator(); var8.hasNext(); writer.markEndOfFile()) {
               long version = (Long)var8.next();
               writer.markStartOfFile(namespace + "/" + objectId + "/" + version + ".txt");

               try {
                  writer.write(blobStore.retrieve(namespace, objectId, version));
               } catch (StageException var12) {
                  LOG.error("Can't retrieve {}:{}:{}: {}", new Object[]{namespace, objectId, version, var12.toString(), var12});
               }
            }
         }
      }

   }
}
