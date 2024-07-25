package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.sforce.soap.partner.PartnerConnection;
import org.eclipse.jetty.client.HttpClient;

public interface Bulk2Environment {
   PartnerConnection getPartnerConnection();

   HttpClient getHttpClient();
}
