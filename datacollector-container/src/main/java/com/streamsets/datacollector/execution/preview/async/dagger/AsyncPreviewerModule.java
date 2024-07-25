package com.streamsets.datacollector.execution.preview.async.dagger;

import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.PreviewerListener;
import com.streamsets.datacollector.execution.preview.async.AsyncPreviewer;
import com.streamsets.datacollector.execution.preview.sync.SyncPreviewer;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.Module;
import dagger.ObjectGraph;
import dagger.Provides;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.inject.Named;

@Module(
   injects = {Previewer.class},
   library = true,
   complete = false
)
public class AsyncPreviewerModule {
   private final String id;
   private final String user;
   private final String name;
   private final String rev;
   private final ObjectGraph objectGraph;
   private final PreviewerListener previewerListener;
   private final List interceptorConfs;
   private final Function afterActionsFunction;
   private final Map connections;

   public AsyncPreviewerModule(String id, String user, String name, String rev, PreviewerListener previewerListener, ObjectGraph objectGraph, List interceptorConfs, Function afterActionsFunction, Map connections) {
      this.id = id;
      this.user = user;
      this.name = name;
      this.rev = rev;
      this.objectGraph = objectGraph;
      this.previewerListener = previewerListener;
      this.interceptorConfs = interceptorConfs;
      this.afterActionsFunction = afterActionsFunction;
      this.connections = connections;
   }

   @Provides
   public SyncPreviewer providePreviewer() {
      return new SyncPreviewer(this.id, this.user, this.name, this.rev, this.previewerListener, this.objectGraph, this.interceptorConfs, this.afterActionsFunction, this.connections);
   }

   @Provides
   public Previewer provideAsyncPreviewer(SyncPreviewer previewer, @Named("previewExecutor") SafeScheduledExecutorService asyncExecutor) {
      return new AsyncPreviewer(previewer, asyncExecutor);
   }
}
