package com.streamsets.pipeline.lib.salesforce;

import com.sforce.soap.partner.PartnerConnection;

public interface Bulk2Stage extends ForceSessionConsumer {
   Bulk2RecordCreator getRecordCreator();

   PartnerConnection getPartnerConnection();

   Bulk2InputConfigBean getForceConfig();
}
