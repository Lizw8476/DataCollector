package com.streamsets.pipeline.stage.processor.lookup;

import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.ForceBulkReader;
import com.streamsets.pipeline.lib.salesforce.ForceCollector;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class ForceLookupBulkLoader extends CacheLoader<String, Optional> {
   private static final Logger LOG = LoggerFactory.getLogger(ForceLookupBulkLoader.class);
   private static final int BATCH_SIZE = 1000;
   private final ForceBulkReader bulkReader;
   private final ForceLookupProcessor processor;

   ForceLookupBulkLoader(ForceLookupProcessor processor) {
      this.processor = processor;
      this.bulkReader = new ForceBulkReader(processor);
   }

   public Optional load(String key) throws Exception {
      return this.lookupValuesForRecord(key);
   }

   private Optional lookupValuesForRecord(final String preparedQuery) throws StageException {
      final List lookupItems = new ArrayList();

      for(String offset = ""; offset != null; offset = this.bulkReader.produce(offset, 1000, new ForceCollector() {
         public String addRecord(LinkedHashMap f, int numRecords) {
            lookupItems.add(f);
            return "";
         }

         public String prepareQuery(String offset) {
            return preparedQuery;
         }

         public boolean isDestroyed() {
            return ForceLookupBulkLoader.this.processor.isDestroyed();
         }
      })) {
      }

      return lookupItems.isEmpty() ? Optional.empty() : Optional.of(lookupItems);
   }
}
