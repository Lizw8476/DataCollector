package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.Label;
import java.util.Map;
import org.apache.commons.text.StringSubstitutor;

public enum ConnectionTypeValues implements Label {
   SERVICE_NAME("Thin Style - Service Name", "jdbc:oracle:thin:@//${" + ConnectionTypeValues.Parameters.host.name() + "}" + ":" + "${" + ConnectionTypeValues.Parameters.port.name() + "}" + "/" + "${" + ConnectionTypeValues.Parameters.service.name() + "}"),
   SYSTEM_IDENTIFIER("Thin Style - System Identifier (SID)", "jdbc:oracle:thin:@${" + ConnectionTypeValues.Parameters.host.name() + "}" + ":" + "${" + ConnectionTypeValues.Parameters.port.name() + "}" + "/" + "${" + ConnectionTypeValues.Parameters.system.name() + "}"),
   TNS_CONNECTION("Net Connection Descriptor", "jdbc:oracle:thin:@${" + ConnectionTypeValues.Parameters.connection.name() + "}"),
   TNS_ALIAS("Net Connection Alias", "jdbc:oracle:thin:@${" + ConnectionTypeValues.Parameters.alias.name() + "}"),
   CONNECTION_URL("Easy Connect", "${" + ConnectionTypeValues.Parameters.url.name() + "}");

   private final String label;
   private final String template;

   private ConnectionTypeValues(String label, String template) {
      this.label = label;
      this.template = template;
   }

   public String getLabel() {
      return this.label;
   }

   public String getTemplate() {
      return this.template;
   }

   public String url(Map parameters) {
      return StringSubstitutor.replace(this.template, parameters, "${", "}");
   }

   // $FF: synthetic method
   private static ConnectionTypeValues[] $values() {
      return new ConnectionTypeValues[]{SERVICE_NAME, SYSTEM_IDENTIFIER, TNS_CONNECTION, TNS_ALIAS, CONNECTION_URL};
   }

   public static enum Parameters {
      host,
      port,
      service,
      system,
      connection,
      alias,
      url;

      // $FF: synthetic method
      private static Parameters[] $values() {
         return new Parameters[]{host, port, service, system, connection, alias, url};
      }
   }
}
