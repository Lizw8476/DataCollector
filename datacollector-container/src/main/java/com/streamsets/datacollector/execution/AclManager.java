package com.streamsets.datacollector.execution;

import com.google.common.base.Predicate;
import com.google.common.collect.Collections2;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.runner.explorer.Explorer;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Action;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AclManager implements Manager {
   private static final Logger LOG = LoggerFactory.getLogger(AclManager.class);
   private final Manager manager;
   private final AclStoreTask aclStore;
   private final UserJson currentUser;

   public AclManager(Manager manager, AclStoreTask aclStore, UserJson currentUser) {
      this.manager = manager;
      this.aclStore = aclStore;
      this.currentUser = currentUser;
   }

   public String getName() {
      return "AclManager";
   }

   public void init() {
      this.manager.init();
   }

   public void run() {
      this.manager.run();
   }

   public void waitWhileRunning() throws InterruptedException {
      this.manager.waitWhileRunning();
   }

   public void stop() {
      this.manager.stop();
   }

   public Task.Status getStatus() {
      return this.manager.getStatus();
   }

   public Previewer createPreviewer(String user, String name, String rev, List interceptorConfs, Function afterActionsFunction, boolean remote, boolean onlySchema, Map connections) throws PipelineException {
      this.aclStore.validateExecutePermission(name, this.currentUser);
      return this.manager.createPreviewer(user, name, rev, interceptorConfs, afterActionsFunction, remote, onlySchema, connections);
   }

   public Previewer getPreviewer(String previewerId) {
      return this.manager.getPreviewer(previewerId);
   }

   public Runner getRunner(String name, String rev) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      Runner runner = this.manager.getRunner(name, rev);
      return new AclRunner(runner, this.aclStore, this.currentUser);
   }

   public List getPipelines() throws PipelineException {
      return new ArrayList(this.filterPipelineBasedOnReadAcl());
   }

   public int getPipelineCount() throws PipelineException {
      return this.filterPipelineBasedOnReadAcl().size();
   }

   public PipelineState getPipelineState(String name, String rev) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.manager.getPipelineState(name, rev);
   }

   public PipelineState getPipelineStateFromRunHistory(String jobId, String jobRunCount) throws PipelineException {
      return this.manager.getPipelineStateFromRunHistory(jobId, jobRunCount);
   }

   public boolean isPipelineActive(String name, String rev) throws PipelineException {
      this.aclStore.validateReadPermission(name, this.currentUser);
      return this.manager.isPipelineActive(name, rev);
   }

   public boolean isRemotePipeline(String name, String rev) throws PipelineStoreException {
      return this.manager.isRemotePipeline(name, rev);
   }

   public void addStateEventListener(StateEventListener listener) {
      this.manager.addStateEventListener(listener);
   }

   private Collection filterPipelineBasedOnReadAcl() throws PipelineException {
      return Collections2.filter(this.manager.getPipelines(), new Predicate<PipelineState>() {
         public boolean apply(PipelineState pipelineState) {
            try {
               return AclManager.this.aclStore.isPermissionGranted(pipelineState.getPipelineId(), EnumSet.of(Action.READ), AclManager.this.currentUser);
            } catch (PipelineException var3) {
               AclManager.LOG.warn("Failed to validate ACL");
               return false;
            }
         }
      });
   }

   public Explorer getExplorer(String user, String pipelineId, String rev, String stageId) throws PipelineException {
      this.aclStore.validateReadPermission(pipelineId, this.currentUser);
      return this.manager.getExplorer(user, pipelineId, rev, stageId);
   }

   public Explorer getExplorer(String explorerId) throws PipelineException {
      Explorer explorer = this.manager.getExplorer(explorerId);
      if (explorer != null) {
         this.aclStore.validateReadPermission(explorer.getPipelineId(), this.currentUser);
      }

      return explorer;
   }
}
