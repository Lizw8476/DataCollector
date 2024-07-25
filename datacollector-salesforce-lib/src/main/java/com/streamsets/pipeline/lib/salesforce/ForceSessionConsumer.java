package com.streamsets.pipeline.lib.salesforce;

import com.sforce.soap.partner.PartnerConnection;

public interface ForceSessionConsumer {
   void setPartnerConnection(PartnerConnection var1);

   ForceConfigBean getForceConfig();
}
