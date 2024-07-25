package com.streamsets.pipeline.impl;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

public interface DataCollector {
   void init() throws Exception;

   void destroy();

   URI getServerURI();

   void startPipeline(String var1) throws Exception;

   void createPipeline(String var1) throws Exception;

   List validatePipeline(String var1, String var2) throws IOException;

   void startPipeline() throws Exception;

   void stopPipeline() throws Exception;

   List getWorkerList() throws URISyntaxException;

   String storeRules(String var1, String var2, String var3) throws Exception;
}
