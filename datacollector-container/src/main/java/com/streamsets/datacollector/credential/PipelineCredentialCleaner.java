package com.streamsets.datacollector.credential;

import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.pipeline.api.credential.ManagedCredentialStore;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipelineCredentialCleaner implements StateEventListener {
   private static final Logger LOG = LoggerFactory.getLogger(PipelineCredentialCleaner.class);
   private ManagedCredentialStore managedCredentialStore;

   PipelineCredentialCleaner(ManagedCredentialStore managedCredentialStore) {
      this.managedCredentialStore = managedCredentialStore;
   }

   public synchronized void onStateChange(PipelineState fromState, PipelineState toState, String toStateJson, ThreadUsage threadUsage, Map offset) throws PipelineException {
      String pipelineSecretPrefixToCheck = ("PIPELINE_VAULT_" + toState.getPipelineId()).toLowerCase();
      if (toState.getStatus() == PipelineStatus.DELETED) {
         LOG.info("Triggered clean up of managed credentials for pipeline {}", toState.getPipelineId());
         Optional.ofNullable(managedCredentialStore)
                 .ifPresent(m -> m.getNames()
                         .stream()
                         .filter(n -> n.toLowerCase().startsWith(pipelineSecretPrefixToCheck))
                         .forEach(managedCredentialStore::delete)
                 );
      }
   }
}
