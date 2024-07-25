package com.streamsets.datacollector.credential.cyberark;

import com.streamsets.pipeline.api.StageException;
import java.util.Map;

public class LocalFetcher implements Fetcher {
   public void init(Configuration conf) {
      throw new UnsupportedOperationException();
   }

   public String fetch(String group, String name, Map options) throws StageException {
      throw new UnsupportedOperationException();
   }

   public void destroy() {
      throw new UnsupportedOperationException();
   }
}
