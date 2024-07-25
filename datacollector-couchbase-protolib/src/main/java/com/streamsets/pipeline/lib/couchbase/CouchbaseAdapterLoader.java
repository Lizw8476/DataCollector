package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;
import org.apache.commons.lang.StringUtils;

public class CouchbaseAdapterLoader {
   private CouchbaseAdapterLoader() {
   }

   public static CouchbaseAdapter adapter() {
      List adapters = new ArrayList();
      ServiceLoader loader = ServiceLoader.load(CouchbaseAdapter.class);
      Objects.requireNonNull(adapters);
      loader.forEach(adapters::add);
      if (adapters.size() != 1) {
         throw new RuntimeException(Utils.format("Unexpected number of loaders, found {} instead of 1: {}", new Object[]{adapters.size(), StringUtils.join(adapters, ", ")}));
      } else {
         return (CouchbaseAdapter)adapters.stream().findFirst().get();
      }
   }
}
