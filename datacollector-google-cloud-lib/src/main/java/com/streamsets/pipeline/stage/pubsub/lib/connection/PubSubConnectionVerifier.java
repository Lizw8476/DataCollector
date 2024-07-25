package com.streamsets.pipeline.stage.pubsub.lib.connection;

import com.google.api.gax.core.CredentialsProvider;
import com.google.cloud.pubsub.v1.SubscriptionAdminClient;
import com.google.cloud.pubsub.v1.SubscriptionAdminSettings;
import com.google.cloud.pubsub.v1.TopicAdminSettings;
import com.google.pubsub.v1.ListSubscriptionsRequest;
import com.google.pubsub.v1.Subscription;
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
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.googlecloud.GoogleCloudCredentialsConfig;
import com.streamsets.pipeline.stage.GooglePubSubConnection;
import com.streamsets.pipeline.stage.common.CredentialsProviderType;
import com.streamsets.pipeline.stage.common.GoogleConnectionGroups;
import com.streamsets.pipeline.stage.pubsub.lib.Errors;
import com.streamsets.pipeline.stage.pubsub.lib.Groups;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Google Pub Sub Connection Verifier",
   description = "Verifies connections for Google Pub Sub",
   upgraderDef = "upgrader/PubSubConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(GoogleConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_GOOGLE_PUB_SUB",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class PubSubConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(PubSubConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_GOOGLE_PUB_SUB",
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
   public GooglePubSubConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      GoogleCloudCredentialsConfig credentialsConfig = new PubSubVerifierCredentialsConfig();
      credentialsConfig.getCredentialsProvider(this.getContext(), issues).ifPresent((provider) -> {
         try {
            ((TopicAdminSettings.Builder)TopicAdminSettings.newBuilder().setCredentialsProvider(provider)).build();
         } catch (IOException var4) {
            LOG.error(Errors.PUBSUB_04.getMessage(), var4.toString(), var4);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_04, new Object[]{var4.toString()}));
         }

         if (issues.isEmpty()) {
            issues.addAll(this.testAdminSubscriptionSettings(provider));
         }

      });
      return issues;
   }

   private List testAdminSubscriptionSettings(CredentialsProvider provider) {
      List issues = new ArrayList();
      SubscriptionAdminSettings subAdminSettings = null;

      try {
         subAdminSettings = ((SubscriptionAdminSettings.Builder)SubscriptionAdminSettings.newBuilder().setCredentialsProvider(provider)).build();
      } catch (IOException var5) {
         LOG.error(Errors.PUBSUB_04.getMessage(), var5.toString(), var5);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_04, new Object[]{var5.toString()}));
      }

      if (issues.isEmpty()) {
         issues.addAll(this.testAdminListSubscription(subAdminSettings));
      }

      return issues;
   }

   private List testAdminListSubscription(SubscriptionAdminSettings subAdminSettings) {
      List issues = new ArrayList();

      try {
         SubscriptionAdminClient subscriptionAdminClient = SubscriptionAdminClient.create(subAdminSettings);

         try {
            ListSubscriptionsRequest listSubscriptionsRequest = ListSubscriptionsRequest.newBuilder().setProject("projects/" + this.connection.getProjectId()).build();
            SubscriptionAdminClient.ListSubscriptionsPagedResponse response = subscriptionAdminClient.listSubscriptions(listSubscriptionsRequest);
            Iterable subscriptions = response.iterateAll();
            Iterator var7 = subscriptions.iterator();

            while(var7.hasNext()) {
               Subscription subscription = (Subscription)var7.next();
               LOG.info("Subscription '{}' exists for topic '{}'", subscription.getName(), subscription.getTopic());
            }
         } catch (Throwable var10) {
            if (subscriptionAdminClient != null) {
               try {
                  subscriptionAdminClient.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (subscriptionAdminClient != null) {
            subscriptionAdminClient.close();
         }
      } catch (IOException var11) {
         LOG.error(Errors.PUBSUB_04.getMessage(), var11.toString(), var11);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_04, new Object[]{var11.toString()}));
      }

      return issues;
   }

   private class PubSubVerifierCredentialsConfig extends GoogleCloudCredentialsConfig {
      private PubSubVerifierCredentialsConfig() {
      }

      public CredentialsProviderType getCredentialsProvider() {
         return PubSubConnectionVerifier.this.connection.getCredentialsProvider();
      }

      public String getPath() {
         return PubSubConnectionVerifier.this.connection.getPath();
      }

      public String getProjectId() {
         return PubSubConnectionVerifier.this.connection.getProjectId();
      }

      public CredentialValue getCredentialsFileContent() {
         return PubSubConnectionVerifier.this.connection.credentialsFileContent;
      }

      // $FF: synthetic method
      PubSubVerifierCredentialsConfig(Object x1) {
         this();
      }
   }
}
