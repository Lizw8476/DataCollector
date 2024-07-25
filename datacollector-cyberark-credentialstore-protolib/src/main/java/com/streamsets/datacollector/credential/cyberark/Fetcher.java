package com.streamsets.datacollector.credential.cyberark;

import com.streamsets.pipeline.api.StageException;
import java.util.Map;

public interface Fetcher {
   void init(Configuration var1);

   String fetch(String var1, String var2, Map var3) throws StageException;

   void destroy();
}
