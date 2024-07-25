package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;

public interface ForceRecordCreator {
   String SOBJECT_TYPE_ATTRIBUTE = "salesforce.sobjectType";

   void init() throws StageException;

   void destroy();

   Record createRecord(String var1, Object var2) throws StageException;

   boolean isCountQuery();
}
