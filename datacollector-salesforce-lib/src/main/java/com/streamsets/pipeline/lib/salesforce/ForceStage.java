package com.streamsets.pipeline.lib.salesforce;

import com.sforce.async.BulkConnection;

public interface ForceStage {
   BulkConnection getBulkConnection();

   ForceRecordCreator getRecordCreator();

   LegacyForceInputConfigBean getConfig();
}
