package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.salesforce.connection.SalesforceConnection;
import java.util.ArrayList;
import java.util.List;

public class ForceConfigBean {
   public static final String CONF_PREFIX = "forceConfig.";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_SALESFORCE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public SalesforceConnection connection;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Compression",
      displayPosition = 1000
   )
   public boolean useCompression;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Show Debug Trace",
      displayPosition = 1010
   )
   public boolean showTrace;

   public List init(Stage.Context context, String prefix) {
      List issues = new ArrayList();
      if (this.connection.mutualAuth.useMutualAuth) {
         this.connection.mutualAuth.init(context, prefix + "mutualAuth.", issues);
      }

      return issues;
   }
}
