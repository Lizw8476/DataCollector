package com.streamsets.pipeline.lib.connection.couchbase;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Couchbase",
   type = "STREAMSETS_COUCHBASE",
   description = "Connects to Couchbase Cluster",
   version = 1,
   upgraderDef = "upgrader/CouchbaseConnectionUpgrader.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(Groups.class)
public class CouchbaseConnection {
   public static final String TYPE = "STREAMSETS_COUCHBASE";
   @ConfigDefBean(
      groups = {"COUCHBASE"}
   )
   public CouchbaseConfig couchbase = new CouchbaseConfig();
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public CredentialsConfig credentials = new CredentialsConfig();
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public TlsConfigBean tls = new TlsConfigBean();
}
