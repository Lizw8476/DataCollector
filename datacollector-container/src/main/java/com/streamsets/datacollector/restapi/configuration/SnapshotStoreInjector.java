package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.execution.SnapshotStore;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class SnapshotStoreInjector implements Factory<SnapshotStore> {
   public static final String SNAPSHOT_STORE = "snapshot-store";
   private final SnapshotStore snapshotStore;

   @Inject
   public SnapshotStoreInjector(HttpServletRequest request) {
      this.snapshotStore = (SnapshotStore)request.getServletContext().getAttribute("snapshot-store");
   }

   public SnapshotStore provide() {
      return this.snapshotStore;
   }

   public void dispose(SnapshotStore snapshotStore) {
   }
}
