package com.streamsets.pipeline.common.coap;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.coap.Errors;
import com.streamsets.pipeline.lib.coap.Groups;
import com.streamsets.pipeline.stage.common.coap.CoapClientConnection;
import com.streamsets.pipeline.stage.common.coap.CoapClientConnectionGroups;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.californium.core.CoapClient;

@StageDef(
   version = 1,
   label = "CoAP Client Connection Verifier",
   description = "Verifies connections for CoAP Client",
   upgraderDef = "upgrader/CoapClientConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(CoapClientConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_COAP_CLIENT",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class CoapClientConnectionVerifier extends ConnectionVerifier {
   private static final int COAP_TIMEOUT_MILLIS = 2000;
   private static final String CONF_RESOURCE_URL = "conf.resourceUrl";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_COAP_CLIENT",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public CoapClientConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();

      try {
         URI coapURI = new URI(this.connection.resourceUrl);
         CoapClient coapClient = new CoapClient(coapURI);
         coapClient.setTimeout(2000L);
         if (!coapClient.ping()) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.COAP.toString(), "conf.resourceUrl", Errors.COAP_03, new Object[]{"Ping to CoAP URL failed"}));
         }
      } catch (URISyntaxException var4) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.COAP.toString(), "conf.resourceUrl", Errors.COAP_03, new Object[]{var4.getMessage()}));
      }

      return issues;
   }
}
