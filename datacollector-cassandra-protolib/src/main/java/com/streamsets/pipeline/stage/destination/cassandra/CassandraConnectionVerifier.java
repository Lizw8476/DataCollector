package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.Cluster;
import com.datastax.driver.core.Session;
import com.datastax.driver.core.exceptions.AuthenticationException;
import com.datastax.driver.core.exceptions.NoHostAvailableException;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.connection.cassandra.CassandraConnection;
import com.streamsets.pipeline.lib.connection.cassandra.CassandraConnectionGroups;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Cassandra Connection Verifier",
   description = "Verifies connections for Cassandra",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(CassandraConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_CASSANDRA",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class CassandraConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(CassandraConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_CASSANDRA",
      label = "Connection",
      displayPosition = -500,
      group = "#0",
      defaultValue = "MANUAL"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public CassandraConnection connection = new CassandraConnection();

   protected List initConnection() {
      List issues = new ArrayList();
      verifyAuthProvider(issues, this.connection, this.getContext());
      if (issues.isEmpty()) {
         verifyContactPoints(issues, this.connection, this.getContext());
      }

      if (issues.isEmpty()) {
         Cluster cluster = CassandraCluster.getCluster(this.connection);

         try {
            Session session = cluster.connect();
            IOUtils.closeQuietly(session);
            IOUtils.closeQuietly(cluster);
         } catch (AuthenticationException | IllegalStateException | NoHostAvailableException var4) {
            LOG.error(Errors.CASSANDRA_03.getMessage(), var4, var4);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(null, null, Errors.CASSANDRA_03, new Object[]{var4.toString()}));
         }
      }

      return issues;
   }

   public static void verifyAuthProvider(List issues, CassandraConnection connection, Stage.Context context) {
      try {
         CassandraAuthProvider.getAuthProvider(connection.authProviderOption, connection.credentialsConfig.username.get(), connection.credentialsConfig.password.get());
      } catch (StageException | NoClassDefFoundError var4) {
         LOG.error(Errors.CASSANDRA_10.getMessage(), connection.authProviderOption, var4);
         issues.add(context.createConfigIssue("CASSANDRA", "authProviderOption", Errors.CASSANDRA_10, new Object[]{connection.authProviderOption}));
      }

   }

   public static void verifyContactPoints(List issues, CassandraConnection connection, Stage.Context context) {
      String CONTACT_POINTS = "contactPoints";
      if (connection.contactPoints.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.CASSANDRA.name(), "contactPoints", Errors.CASSANDRA_00, new Object[0]));
      }

      if (connection.contactPoints.stream().anyMatch(String::isEmpty)) {
         issues.add(context.createConfigIssue(Groups.CASSANDRA.name(), "contactPoints", Errors.CASSANDRA_01, new Object[0]));
      }

      List contactPoints = new ArrayList(connection.contactPoints.size());
      Iterator var5 = connection.contactPoints.iterator();

      while(var5.hasNext()) {
         String address = (String)var5.next();

         try {
            contactPoints.add(InetAddress.getByName(address));
         } catch (UnknownHostException var8) {
            LOG.error(Errors.CASSANDRA_04.getMessage(), address, var8);
            issues.add(context.createConfigIssue(Groups.CASSANDRA.name(), "contactPoints", Errors.CASSANDRA_04, new Object[]{address}));
         }
      }

      if (contactPoints.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.CASSANDRA.name(), "contactPoints", Errors.CASSANDRA_00, new Object[0]));
      }

   }
}
