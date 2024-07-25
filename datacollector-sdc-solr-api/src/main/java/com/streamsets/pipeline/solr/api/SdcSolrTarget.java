package com.streamsets.pipeline.solr.api;

import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface SdcSolrTarget {
   String NAME = "name";
   String REQUIRED = "required";

   void init() throws Exception;

   void destroy() throws IOException;

   void add(Map var1) throws StageException;

   void add(List var1) throws StageException;

   void commit() throws StageException;

   String getVersion();

   List getRequiredFieldNamesMap();

   List getOptionalFieldNamesMap();
}
