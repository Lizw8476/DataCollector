package com.streamsets.pipeline.lib.salesforce;

import com.sforce.soap.partner.Connector;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.sforce.ws.SessionRenewer;
import com.streamsets.pipeline.api.StageException;
import javax.xml.namespace.QName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceSessionRenewer implements SessionRenewer {
   private static final Logger LOG = LoggerFactory.getLogger(ForceSessionRenewer.class);
   private ForceSessionConsumer consumer;

   public ForceSessionRenewer(ForceSessionConsumer consumer) {
      this.consumer = consumer;
   }

   public SessionRenewer.SessionRenewalHeader renewSession(ConnectorConfig config) throws ConnectionException {
      LOG.info("Renewing Salesforce session");

      PartnerConnection partnerConnection;
      try {
         partnerConnection = Connector.newConnection(ForceUtils.createPartnerConfig(this.consumer.getForceConfig(), this));
      } catch (StageException var4) {
         throw new ConnectionException("Can't create partner config", var4);
      }

      SessionRenewer.SessionRenewalHeader header = new SessionRenewer.SessionRenewalHeader();
      header.name = new QName("urn:enterprise.soap.sforce.com", "SessionHeader");
      header.headerElement = partnerConnection.getSessionHeader();
      this.consumer.setPartnerConnection(partnerConnection);
      return header;
   }
}
